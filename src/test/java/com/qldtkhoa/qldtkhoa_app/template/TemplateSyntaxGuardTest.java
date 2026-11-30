package com.qldtkhoa.qldtkhoa_app.template;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateSyntaxGuardTest {

    private static final Path TEMPLATES_ROOT = Path.of("src/main/resources/templates");

    // @beanName inside ${...} (excludes email addresses like 'a@b.vn')
    private static final Pattern SPEL_BEAN_REF = Pattern.compile("\\$\\{[^}]*(?<![A-Za-z0-9_.])@[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern BARE_JAVA_STATIC_CALL = Pattern.compile(
            "[\\$\\*]\\{[^}]*(?<![A-Za-z0-9_.])(?:Boolean|Objects|String|Integer|Long|Double|Float|Short|Byte|Character|Math|Collections|Arrays|List|Map|Set|Optional|LocalDate|LocalDateTime|Instant|BigDecimal|System|Runtime|Class)\\.[A-Za-z_]",
            Pattern.DOTALL
    );
    private static final Pattern REMOVED_THYMELEAF_31_OBJECTS = Pattern.compile("#(?:request|session|response|servletContext)\\b");
    private static final Pattern FORBIDDEN_XSS_SINKS = Pattern.compile("th:utext\\s*=|\\[\\(");
    private static final Pattern PLAIN_HTML_ATTR_WITH_SPEL = Pattern.compile(
            "(?<![a-zA-Z0-9_:-])(?:aria-label|title|href|action|src|value|placeholder|alt)\\s*=\\s*\"[^\"]*\\$\\{",
            Pattern.DOTALL
    );
    private static final Pattern RESTRICTED_ATTRIBUTES = Pattern.compile(
            "\\bth:(?:href|src|action|style|on[a-z]+|replace|insert)\\s*=\\s*\"([^\"]*)\"",
            Pattern.DOTALL
    );
    private static final Pattern PREPROCESSING_EXPR = Pattern.compile("__\\$\\{([^}]*)\\}__", Pattern.DOTALL);
    private static final Pattern RESTRICTED_EXPRESSION_TOKENS = Pattern.compile("T\\(|\\bnew\\s+[A-Z]|\\bparam\\.");
    private static final Pattern URL_CONCAT_ATTRIBUTE = Pattern.compile(
            "\\bth:(?:action|href|src)\\s*=\\s*\"[^\"]*\\$\\{[^\"]*(?:'[^']*'\\s*\\+|\\+\\s*'[^']*')",
            Pattern.DOTALL
    );
    private static final Pattern TH_WITH_ATTR = Pattern.compile("\\bth:with\\s*=\\s*\"([^\"]*)\"", Pattern.DOTALL);
    private static final Pattern TH_COND_ATTR = Pattern.compile("\\bth:(?:if|unless)\\s*=\\s*\"([^\"]*)\"", Pattern.DOTALL);

    @Test
    @DisplayName("Toàn bộ template Thymeleaf không chứa biểu thức bị Thymeleaf 3.1 cấm, static Java call, th:with+th:if cùng thẻ, nối chuỗi URL hoặc XSS sink")
    void allTemplates_complyWithThymeleaf31AndSecurityRules() throws IOException {
        assertThat(Files.isDirectory(TEMPLATES_ROOT)).isTrue();

        List<String> violations = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(TEMPLATES_ROOT)) {
            List<Path> htmlFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".html"))
                    .sorted()
                    .toList();

            assertThat(htmlFiles).isNotEmpty();

            for (Path file : htmlFiles) {
                String relativePath = TEMPLATES_ROOT.relativize(file).toString().replace('\\', '/');
                String content = Files.readString(file, StandardCharsets.UTF_8);
                List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);

                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i);
                    int lineNumber = i + 1;
                    String trimmed = line.trim();

                    if (SPEL_BEAN_REF.matcher(line).find()) {
                        violations.add(relativePath + ":" + lineNumber + " [SpEL @beanName forbidden in Thymeleaf 3.1]: " + trimmed);
                    }
                    if (REMOVED_THYMELEAF_31_OBJECTS.matcher(line).find()) {
                        violations.add(relativePath + ":" + lineNumber + " [Removed #request/#session/#response/#servletContext]: " + trimmed);
                    }
                    if (FORBIDDEN_XSS_SINKS.matcher(line).find()) {
                        violations.add(relativePath + ":" + lineNumber + " [Forbidden XSS sink th:utext or [(...)]]: " + trimmed);
                    }
                }

                checkMultilinePattern(violations, relativePath, content, lines, RESTRICTED_ATTRIBUTES, true);
                checkMultilinePattern(violations, relativePath, content, lines, PREPROCESSING_EXPR, true);
                checkMultilinePattern(violations, relativePath, content, lines, URL_CONCAT_ATTRIBUTE, false);
                checkSimpleMultilinePattern(violations, relativePath, content, lines, BARE_JAVA_STATIC_CALL,
                        "[Bare Java static class call in SpEL (e.g. Boolean.TRUE); use == true/false or model/helper]");
                checkSimpleMultilinePattern(violations, relativePath, content, lines, PLAIN_HTML_ATTR_WITH_SPEL,
                        "[Unprocessed ${...} in plain HTML attribute; missing th: or th:attr]");
                checkThWithBeforeThIfOnSameTag(violations, relativePath, content, lines);
            }
        }

        assertThat(violations)
                .withFailMessage("Phát hiện vi phạm Thymeleaf/bảo mật trong template:\n%s", String.join("\n", violations))
                .isEmpty();
    }

    private void checkSimpleMultilinePattern(
            List<String> violations,
            String relativePath,
            String content,
            List<String> lines,
            Pattern pattern,
            String reason) {
        Matcher matcher = pattern.matcher(content);
        while (matcher.find()) {
            int lineNumber = lineNumberAt(content, matcher.start());
            String trimmed = lineNumber <= lines.size() ? lines.get(lineNumber - 1).trim() : "";
            violations.add(relativePath + ":" + lineNumber + " " + reason + ": " + trimmed);
        }
    }

    private void checkThWithBeforeThIfOnSameTag(
            List<String> violations,
            String relativePath,
            String content,
            List<String> lines) {
        int i = 0;
        int len = content.length();
        while (i < len) {
            int lt = content.indexOf('<', i);
            if (lt < 0) {
                break;
            }
            if (content.startsWith("<!--", lt)) {
                int commentEnd = content.indexOf("-->", lt + 4);
                i = commentEnd < 0 ? len : commentEnd + 3;
                continue;
            }
            if (lt + 1 >= len || !Character.isLetter(content.charAt(lt + 1))) {
                i = lt + 1;
                continue;
            }
            int gt = findClosingTagBracket(content, lt + 1);
            if (gt < 0) {
                break;
            }
            String tag = content.substring(lt, gt + 1);
            Matcher withMatcher = TH_WITH_ATTR.matcher(tag);
            Matcher condMatcher = TH_COND_ATTR.matcher(tag);
            if (withMatcher.find() && condMatcher.find()) {
                String condExpr = condMatcher.group(1);
                for (String varName : extractThWithVarNames(withMatcher.group(1))) {
                    Pattern varUsage = Pattern.compile("(?<![.#\\w])" + Pattern.quote(varName) + "\\b");
                    if (varUsage.matcher(condExpr).find()) {
                        int lineNumber = lineNumberAt(content, lt);
                        String trimmed = lineNumber <= lines.size() ? lines.get(lineNumber - 1).trim() : "";
                        violations.add(relativePath + ":" + lineNumber
                                + " [th:if/th:unless executes before th:with on same element (var '" + varName + "')]: "
                                + trimmed);
                    }
                }
            }
            i = gt + 1;
        }
    }

    private int findClosingTagBracket(String content, int start) {
        boolean inDouble = false;
        boolean inSingle = false;
        for (int i = start; i < content.length(); i++) {
            char c = content.charAt(i);
            if (c == '"' && !inSingle) {
                inDouble = !inDouble;
            } else if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
            } else if (c == '>' && !inDouble && !inSingle) {
                return i;
            }
        }
        return -1;
    }

    private List<String> extractThWithVarNames(String withExpr) {
        List<String> names = new ArrayList<>();
        int parenDepth = 0;
        int braceDepth = 0;
        int bracketDepth = 0;
        boolean inSingleQuote = false;
        int segmentStart = 0;

        for (int i = 0; i <= withExpr.length(); i++) {
            boolean atEnd = (i == withExpr.length());
            char c = atEnd ? ',' : withExpr.charAt(i);
            if (!atEnd) {
                if (c == '\'' && (i == 0 || withExpr.charAt(i - 1) != '\\')) {
                    inSingleQuote = !inSingleQuote;
                } else if (!inSingleQuote) {
                    if (c == '(') parenDepth++;
                    else if (c == ')' && parenDepth > 0) parenDepth--;
                    else if (c == '{') braceDepth++;
                    else if (c == '}' && braceDepth > 0) braceDepth--;
                    else if (c == '[') bracketDepth++;
                    else if (c == ']' && bracketDepth > 0) bracketDepth--;
                }
            }
            if (atEnd || (c == ',' && !inSingleQuote && parenDepth == 0 && braceDepth == 0 && bracketDepth == 0)) {
                String assignment = withExpr.substring(segmentStart, i).trim();
                int eqIdx = assignment.indexOf('=');
                if (eqIdx > 0) {
                    String varName = assignment.substring(0, eqIdx).trim();
                    if (varName.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                        names.add(varName);
                    }
                }
                segmentStart = i + 1;
            }
        }
        return names;
    }

    private void checkMultilinePattern(
            List<String> violations,
            String relativePath,
            String content,
            List<String> lines,
            Pattern pattern,
            boolean checkInnerTokens) {
        Matcher matcher = pattern.matcher(content);
        while (matcher.find()) {
            String target = checkInnerTokens ? matcher.group(1) : matcher.group(0);
            if (checkInnerTokens && !RESTRICTED_EXPRESSION_TOKENS.matcher(target).find()) {
                continue;
            }
            int lineNumber = lineNumberAt(content, matcher.start());
            String trimmed = lineNumber <= lines.size() ? lines.get(lineNumber - 1).trim() : "";
            String reason = checkInnerTokens
                    ? "[Restricted T()/new/param.* in sensitive attribute or preprocessing]"
                    : "[String concatenation in URL attribute; use @{...}]";
            violations.add(relativePath + ":" + lineNumber + " " + reason + ": " + trimmed);
        }
    }

    private int lineNumberAt(String content, int offset) {
        int line = 1;
        for (int i = 0; i < offset && i < content.length(); i++) {
            if (content.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }
}

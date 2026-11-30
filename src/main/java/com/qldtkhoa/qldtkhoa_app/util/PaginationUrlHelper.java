package com.qldtkhoa.qldtkhoa_app.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@Component("pagerUrl")
public class PaginationUrlHelper {

    public String page(String baseUrl, int pageNumber, int pageSize) {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest request = servletAttrs.getRequest();
            UriComponentsBuilder builder = UriComponentsBuilder.fromPath(request.getRequestURI());
            for (Map.Entry<String, String[]> entry : request.getParameterMap().entrySet()) {
                String key = entry.getKey();
                if ("page".equals(key) || "size".equals(key)) {
                    continue;
                }
                String[] values = entry.getValue();
                if (values == null) {
                    continue;
                }
                for (String value : values) {
                    builder.queryParam(key, value);
                }
            }
            return builder
                    .replaceQueryParam("page", pageNumber)
                    .replaceQueryParam("size", pageSize)
                    .build()
                    .encode(StandardCharsets.UTF_8)
                    .toUriString();
        }
        String prefix = (baseUrl != null && !baseUrl.isBlank()) ? baseUrl : "";
        return UriComponentsBuilder.fromPath(prefix)
                .queryParam("page", pageNumber)
                .queryParam("size", pageSize)
                .build()
                .encode(StandardCharsets.UTF_8)
                .toUriString();
    }
}

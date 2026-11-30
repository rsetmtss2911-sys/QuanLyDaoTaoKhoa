package com.qldtkhoa.qldtkhoa_app.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;

class PaginationUrlHelperTest {

    private final PaginationUrlHelper helper = new PaginationUrlHelper();

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("page: Giữ nguyên bộ lọc tìm kiếm, cập nhật page/size và trả về relative URI")
    void page_preservesFiltersAndReturnsRelativeUri() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/sinh-vien");
        request.setParameter("q", "2302");
        request.setParameter("maLopHC", "CNTT2023A");
        request.setParameter("status", "DANG_HOC");
        request.setParameter("sort", "hoTen,asc");
        request.setParameter("page", "0");
        request.setParameter("size", "20");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        String url = helper.page("/admin/sinh-vien", 2, 20);

        assertThat(url).startsWith("/admin/sinh-vien?");
        assertThat(url).doesNotContain("http://");
        assertThat(url).doesNotContain("https://");
        assertThat(url).contains("q=2302");
        assertThat(url).contains("maLopHC=CNTT2023A");
        assertThat(url).contains("status=DANG_HOC");
        assertThat(url).contains("sort=hoTen,asc");
        assertThat(url).contains("page=2");
        assertThat(url).contains("size=20");
    }

    @Test
    @DisplayName("page: Mã hóa UTF-8 an toàn cho tiếng Việt có dấu và ký tự đặc biệt")
    void page_encodesVietnameseAndSpecialCharacters() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/sinh-vien");
        request.setParameter("q", "Nguyễn Văn A {test}&1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        String url = helper.page("/admin/sinh-vien", 1, 20);

        assertThat(url).startsWith("/admin/sinh-vien?");
        assertThat(url).contains("q=Nguy%E1%BB%85n%20V%C4%83n%20A%20%7Btest%7D%261");
        assertThat(url).contains("page=1");
        assertThat(url).contains("size=20");
    }

    @Test
    @DisplayName("page: Fallback sang baseUrl khi không có active ServletRequestAttributes")
    void page_fallsBackToBaseUrlWithoutActiveRequest() {
        RequestContextHolder.resetRequestAttributes();

        String url = helper.page("/admin/khoa", 3, 25);

        assertThat(url).isEqualTo("/admin/khoa?page=3&size=25");
    }
}

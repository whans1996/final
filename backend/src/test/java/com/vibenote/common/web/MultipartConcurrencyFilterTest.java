package com.vibenote.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;

/** FR-1e (#594): 동시에 받는 multipart 업로드 수 상한 (메모리에 올리는 업로드가 힙을 넘지 않게). */
class MultipartConcurrencyFilterTest {

    private final MultipartConcurrencyFilter filter =
            new MultipartConcurrencyFilter(1, new ObjectMapper());

    private static MockHttpServletRequest request(String contentType) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/analyses");
        request.setContentType(contentType);
        request.setUserPrincipal(() -> "1");
        return request;
    }

    @Test
    void FR1e_자리가_찬_동안_온_multipart_요청은_본문을_읽지_않고_429_COMMON_429와_Retry_After다() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<?> first =
                    pool.submit(
                            () -> {
                                filter.doFilter(
                                        request("multipart/form-data; boundary=x"),
                                        new MockHttpServletResponse(),
                                        (req, res) -> {
                                            entered.countDown();
                                            await(release);
                                        });
                                return null;
                            });
            assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();

            AtomicInteger reached = new AtomicInteger();
            MockHttpServletResponse rejected = new MockHttpServletResponse();
            filter.doFilter(
                    request("Multipart/Form-Data; boundary=y"),
                    rejected,
                    (req, res) -> reached.incrementAndGet());

            assertThat(reached).hasValue(0);
            assertThat(rejected.getStatus()).isEqualTo(429);
            assertThat(rejected.getHeader("Retry-After")).isEqualTo("1");
            assertThat(rejected.getContentAsString())
                    .contains("\"code\":\"COMMON_429\"")
                    .contains("1초 뒤 다시");

            // multipart가 아닌 요청은 자리와 무관하다
            filter.doFilter(
                    request("application/json"),
                    new MockHttpServletResponse(),
                    (req, res) -> reached.incrementAndGet());
            assertThat(reached).hasValue(1);

            release.countDown();
            first.get(5, TimeUnit.SECONDS);

            // 앞 요청이 끝나면 다시 받는다
            MockHttpServletResponse next = new MockHttpServletResponse();
            filter.doFilter(
                    request("multipart/form-data; boundary=z"),
                    next,
                    (req, res) -> reached.incrementAndGet());
            assertThat(reached).hasValue(2);
            assertThat(next.getStatus()).isEqualTo(200);
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void FR1e_처리_중_예외가_나도_자리를_돌려준다() throws Exception {
        FilterChain failing =
                (req, res) -> {
                    throw new ServletException("업로드 처리 실패");
                };
        assertThatThrownBy(
                        () ->
                                filter.doFilter(
                                        request("multipart/form-data; boundary=x"),
                                        new MockHttpServletResponse(),
                                        failing))
                .isInstanceOf(ServletException.class);

        AtomicInteger reached = new AtomicInteger();
        filter.doFilter(
                request("multipart/form-data; boundary=x"),
                new MockHttpServletResponse(),
                (req, res) -> reached.incrementAndGet());
        assertThat(reached).hasValue(1);
    }

    @Test
    void 자체점검_로그인하지_않은_multipart_요청은_공개_주소여도_401이고_자리를_차지하지_않는다() throws Exception {
        MockHttpServletRequest anonymous = request("multipart/form-data; boundary=x");
        anonymous.setUserPrincipal(null);
        anonymous.setRequestURI("/uploads/x");
        AtomicInteger reached = new AtomicInteger();
        MockHttpServletResponse rejected = new MockHttpServletResponse();

        filter.doFilter(anonymous, rejected, (req, res) -> reached.incrementAndGet());

        assertThat(reached).hasValue(0);
        assertThat(rejected.getStatus()).isEqualTo(401);
        assertThat(rejected.getContentAsString()).contains("\"code\":\"AUTH_401\"");
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

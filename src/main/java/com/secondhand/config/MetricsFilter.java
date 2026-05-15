package com.secondhand.config;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * API 请求耗时监控过滤器 — 自动记录每个接口的延迟到 Prometheus
 */
@Component
@RequiredArgsConstructor
public class MetricsFilter implements Filter {

    private final MeterRegistry meterRegistry;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request instanceof HttpServletRequest httpRequest) {
            long start = System.nanoTime();
            try {
                chain.doFilter(request, response);
            } finally {
                long duration = System.nanoTime() - start;
                String uri = httpRequest.getRequestURI();
                String method = httpRequest.getMethod();
                Timer.builder("http.server.requests")
                        .tag("uri", uri.replaceAll("/\\d+", "/{id}"))  // 聚合路径
                        .tag("method", method)
                        .register(meterRegistry)
                        .record(duration, TimeUnit.NANOSECONDS);
            }
        } else {
            chain.doFilter(request, response);
        }
    }
}

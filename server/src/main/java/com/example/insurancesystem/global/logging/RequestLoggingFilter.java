package com.example.insurancesystem.global.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@Order(SecurityFilterProperties.DEFAULT_FILTER_ORDER - 1)
public class RequestLoggingFilter extends OncePerRequestFilter {

	public static final String REQUEST_ID = "requestId";
	private static final String REQUEST_ID_HEADER = "X-Request-Id";

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return request.getRequestURI().equals("/actuator/prometheus");
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain
	) throws ServletException, IOException {
		String requestId = UUID.randomUUID().toString();
		long startedAt = System.nanoTime();

		MDC.put(REQUEST_ID, requestId);
		request.setAttribute(REQUEST_ID, requestId);
		response.setHeader(REQUEST_ID_HEADER, requestId);

		try {
			log.debug("request started method={} uri={}", request.getMethod(), request.getRequestURI());
			filterChain.doFilter(request, response);
		} finally {
			long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
			log.info("request completed method={} uri={} status={} elapsedMs={}",
					request.getMethod(), request.getRequestURI(), response.getStatus(), elapsedMs);
			MDC.remove(REQUEST_ID);
		}
	}
}

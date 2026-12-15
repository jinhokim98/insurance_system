package com.example.insurancesystem.customer;

import com.example.insurancesystem.customer.audit.CustomerAccessAuditDeniedHandler;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

public final class AdminCustomerSecurityRules {
	private AdminCustomerSecurityRules() {
	}

	public static HttpSecurity apply(HttpSecurity http, CustomerAccessAuditDeniedHandler deniedHandler)
			throws Exception {
		PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
		return http
				.securityMatchers(matchers -> matchers.requestMatchers(
						paths.matcher(HttpMethod.GET, AdminCustomerController.DETAIL_PATH),
						paths.matcher(HttpMethod.HEAD, AdminCustomerController.DETAIL_PATH)
				))
				.authorizeHttpRequests(auth -> auth.anyRequest().hasRole("REVIEWER"))
				.exceptionHandling(errors -> errors.accessDeniedHandler(deniedHandler));
	}
}

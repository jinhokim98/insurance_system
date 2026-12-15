package com.example.insurancesystem.customer.audit;

import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

public final class CustomerAccessAuditSecurityRules {
	private CustomerAccessAuditSecurityRules() {
	}

	public static HttpSecurity apply(HttpSecurity http) throws Exception {
		PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
		String auditPath = CustomerAccessAuditController.PATH;
		RequestMatcher deletePath = paths.matcher(HttpMethod.DELETE, auditPath);
		RequestMatcher reset = request -> deletePath.matches(request)
				&& "true".equals(request.getHeader(CustomerAccessAuditController.RESET_HEADER));

		return http
				.securityMatchers(matchers -> matchers.requestMatchers(
						paths.matcher(auditPath), paths.matcher(auditPath + "/**")))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(
								paths.matcher(HttpMethod.GET, auditPath),
								paths.matcher(HttpMethod.GET, auditPath + "/{id}"),
								paths.matcher(HttpMethod.HEAD, auditPath),
								paths.matcher(HttpMethod.HEAD, auditPath + "/{id}"),
								reset)
						.hasRole("AUDITOR")
						.anyRequest().denyAll())
				.csrf(csrf -> csrf.ignoringRequestMatchers(reset));
	}
}

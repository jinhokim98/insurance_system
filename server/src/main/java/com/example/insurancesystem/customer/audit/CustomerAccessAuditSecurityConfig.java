package com.example.insurancesystem.customer.audit;

import com.example.insurancesystem.global.security.SelectedManagerFilter;
import com.example.insurancesystem.manager.ManagerRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
public class CustomerAccessAuditSecurityConfig {
	@Bean
	SecurityFilterChain customerAccessAuditSecurityFilterChain(HttpSecurity http, Environment environment,
			ManagerRepository managerRepository)
			throws Exception {
		PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
		String auditPath = CustomerAccessAuditController.PATH;
		boolean local = environment.matchesProfiles("local");
		RequestMatcher deletePath = paths.matcher(HttpMethod.DELETE, auditPath);
		RequestMatcher localReset = request -> local
				&& deletePath.matches(request)
				&& "true".equals(request.getHeader(LocalCustomerAccessAuditResetController.RESET_HEADER));

		return http
				.securityMatchers(matchers -> matchers.requestMatchers(
						paths.matcher(auditPath), paths.matcher(auditPath + "/**")))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(
								paths.matcher(HttpMethod.GET, auditPath),
								paths.matcher(HttpMethod.GET, auditPath + "/{id}"),
								paths.matcher(HttpMethod.HEAD, auditPath),
								paths.matcher(HttpMethod.HEAD, auditPath + "/{id}"),
								localReset)
						.hasRole("AUDITOR")
						.anyRequest().denyAll())
				.csrf(csrf -> csrf.ignoringRequestMatchers(localReset))
				.addFilterBefore(new SelectedManagerFilter(managerRepository), AnonymousAuthenticationFilter.class)
				.sessionManagement(session ->
						session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.build();
	}
}

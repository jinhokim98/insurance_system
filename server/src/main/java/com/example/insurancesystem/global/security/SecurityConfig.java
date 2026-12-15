package com.example.insurancesystem.global.security;

import com.example.insurancesystem.customer.AdminCustomerController;
import com.example.insurancesystem.customer.audit.CustomerAccessAuditDeniedHandler;
import com.example.insurancesystem.manager.ManagerRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
public class SecurityConfig {
	@Bean
	SecurityFilterChain customerDetailSecurityFilterChain(
			HttpSecurity http, CustomerAccessAuditDeniedHandler deniedHandler, ManagerRepository managerRepository
	) throws Exception {
		PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();

		return http
				.securityMatchers(matchers -> matchers.requestMatchers(
						paths.matcher(HttpMethod.GET, AdminCustomerController.DETAIL_PATH),
						paths.matcher(HttpMethod.HEAD, AdminCustomerController.DETAIL_PATH)
				))
				.authorizeHttpRequests(auth -> auth.anyRequest().hasRole("REVIEWER"))
				.exceptionHandling(errors -> errors.accessDeniedHandler(deniedHandler))
				.addFilterBefore(new SelectedManagerFilter(managerRepository), AnonymousAuthenticationFilter.class)
				.sessionManagement(session ->
						session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.build();
	}

}

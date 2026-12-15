package com.example.insurancesystem.global.security;

import com.example.insurancesystem.customer.AdminCustomerSecurityRules;
import com.example.insurancesystem.customer.audit.CustomerAccessAuditDeniedHandler;
import com.example.insurancesystem.customer.audit.CustomerAccessAuditSecurityRules;
import com.example.insurancesystem.manager.ManagerRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

@Configuration
public class SecurityConfig {
	@Bean
	SecurityFilterChain customerDetailSecurityFilterChain(
			HttpSecurity http, CustomerAccessAuditDeniedHandler deniedHandler, ManagerRepository managerRepository
	) throws Exception {
		return buildManagerChain(AdminCustomerSecurityRules.apply(http, deniedHandler), managerRepository);
	}

	@Bean
	SecurityFilterChain customerAccessAuditSecurityFilterChain(
			HttpSecurity http, ManagerRepository managerRepository
	) throws Exception {
		return buildManagerChain(CustomerAccessAuditSecurityRules.apply(http), managerRepository);
	}

	private SecurityFilterChain buildManagerChain(HttpSecurity http, ManagerRepository managerRepository)
			throws Exception {
		return http
				.addFilterBefore(new SelectedManagerFilter(managerRepository), AnonymousAuthenticationFilter.class)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.build();
	}
}

package com.example.insurancesystem.global.security;

import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

public class SelectedManagerFilter extends OncePerRequestFilter {
	private final ManagerRepository managerRepository;

	public SelectedManagerFilter(ManagerRepository managerRepository) {
		this.managerRepository = managerRepository;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		long managerId;
		try {
			managerId = Long.parseLong(request.getHeader("X-Manager-Id"));
		} catch (NumberFormatException invalidId) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		Manager manager = managerId > 0 ? managerRepository.findById(managerId).orElse(null) : null;
		if (manager == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		List<SimpleGrantedAuthority> authorities = switch (manager.getTitle()) {
			case CLAIMS_ADJUSTER, CLAIMS_TEAM_LEADER, CLAIMS_MANAGER ->
					List.of(new SimpleGrantedAuthority("ROLE_REVIEWER"));
			case COMPLIANCE_AUDITOR -> List.of(new SimpleGrantedAuthority("ROLE_AUDITOR"));
			case SYSTEM_ADMIN -> List.of(new SimpleGrantedAuthority("ROLE_SYSTEM_ADMIN"));
			case UNASSIGNED, PAYOUT_AUTHORIZER -> List.of();
		};

		// The selected manager represents the assumed subject of the authorization demo.
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
				"manager:" + manager.getId(), null, authorities));
		SecurityContextHolder.setContext(context);
		try {
			chain.doFilter(request, response);
		} finally {
			SecurityContextHolder.clearContext();
		}
	}
}

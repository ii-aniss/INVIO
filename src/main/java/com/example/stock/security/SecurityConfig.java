package com.example.stock.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	public InMemoryUserDetailsManager userDetailsService(PasswordEncoder passwordEncoder) {
		return new InMemoryUserDetailsManager(
				User.withUsername("admin").password(passwordEncoder.encode("admin123")).roles("ADMIN").build(),
				User.withUsername("anis").password(passwordEncoder.encode("anis@07")).roles("ADMIN").build(),
				User.withUsername("yasser").password(passwordEncoder.encode("yasser@07")).roles("ADMIN").build(),
				User.withUsername("user").password(passwordEncoder.encode("user123")).roles("USER").build());
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http,
			@Value("${spring.h2.console.enabled:false}") boolean h2ConsoleEnabled) throws Exception {
		http
			.authorizeHttpRequests(auth -> {
				auth.requestMatchers("/css/**", "/js/**", "/images/**", "/webjars/**", "/favicon.ico",
						"/login", "/error").permitAll();
				if (h2ConsoleEnabled) {
					auth.requestMatchers("/h2-console/**").hasRole("ADMIN");
				}
				auth.requestMatchers("/", "/stock", "/stock/**").hasAnyRole("ADMIN", "USER");
				auth.requestMatchers("/logout").authenticated();
				auth.anyRequest().hasRole("ADMIN");
			})
			.formLogin(form -> form
				.loginPage("/login")
				.defaultSuccessUrl("/", true)
				.permitAll()
			)
			.logout(logout -> logout
				.logoutUrl("/logout")
				.logoutSuccessUrl("/login?logout")
				.invalidateHttpSession(true)
				.deleteCookies("JSESSIONID")
				.permitAll()
			);

		if (h2ConsoleEnabled) {
			http.csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
				.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));
		}

		return http.build();
	}
}
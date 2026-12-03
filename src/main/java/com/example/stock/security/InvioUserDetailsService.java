package com.example.stock.security;

import com.example.stock.domain.Utilisateur;
import com.example.stock.repository.UtilisateurRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InvioUserDetailsService implements UserDetailsService {

	private final UtilisateurRepository utilisateurRepository;

	public InvioUserDetailsService(UtilisateurRepository utilisateurRepository) {
		this.utilisateurRepository = utilisateurRepository;
	}

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		Utilisateur u = utilisateurRepository.findByUsernameIgnoreCase(username)
				.orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable : " + username));
		return User.builder()
				.username(u.getUsername())
				.password(u.getPassword())
				.roles(u.getRole().name())
				.authorities(List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())))
				.disabled(!u.isActif())
				.build();
	}
}
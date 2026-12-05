package com.example.stock;

import com.example.stock.domain.Fournisseur;
import com.example.stock.repository.FournisseurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class FournisseurPersistenceTests {

	@TempDir
	Path databaseDirectory;

	@Test
	void createsFileDatabaseAndPersistsSupplierAfterRestart() throws Exception {
		Path databaseFile = databaseDirectory.resolve("invio-phase1");
		String jdbcUrl = "jdbc:h2:file:" + databaseFile.toAbsolutePath().toString().replace('\\', '/')
				+ ";AUTO_SERVER=TRUE";

		try (ConfigurableApplicationContext firstRun = startApplication(jdbcUrl)) {
			Fournisseur fournisseur = new Fournisseur("FinalTest");
			fournisseur.setTelephone("0550123456");
			fournisseur.setEmail("contact@example.test");
			fournisseur.setAdresse("Jijel");

			firstRun.getBean(FournisseurRepository.class).saveAndFlush(fournisseur);
		}

		assertThat(Files.exists(databaseDirectory.resolve("invio-phase1.mv.db"))).isTrue();

		try (ConfigurableApplicationContext restarted = startApplication(jdbcUrl)) {
			Fournisseur persisted = restarted.getBean(FournisseurRepository.class)
					.findByNomIgnoreCase("finaltest")
					.orElseThrow();

			assertThat(persisted.getId()).isNotNull();
			assertThat(persisted.getTelephone()).isEqualTo("0550123456");
			assertThat(persisted.getEmail()).isEqualTo("contact@example.test");
			assertThat(persisted.getAdresse()).isEqualTo("Jijel");
		}
	}

	private ConfigurableApplicationContext startApplication(String jdbcUrl) {
		return new SpringApplicationBuilder(GestionStockApplication.class)
				.run("--spring.datasource.url=" + jdbcUrl,
						"--spring.jpa.hibernate.ddl-auto=update",
						"--spring.h2.console.enabled=false",
						"--server.port=0",
						"--spring.main.banner-mode=off");
	}
}
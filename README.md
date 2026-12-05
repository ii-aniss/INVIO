# INVIO — Gestion de stock

Application Spring Boot MVC de gestion de stock, avec pages Thymeleaf et base H2 persistante en mode fichier.

## Prérequis et lancement

- Java 21
- Maven (ou le wrapper Maven inclus)

Depuis PowerShell, lancer l'application avec `.\mvnw.cmd 'spring-boot:run'` ou construire et tester avec `.\mvnw.cmd '-ntp' 'test'`. La base locale est créée sous `data\invio` et conserve les données après redémarrage.

## Demo Credentials

| Rôle | Identifiant | Mot de passe |
| --- | --- | --- |
| ADMIN | `admin` | `admin123` |
| ADMIN | `anis` | `anis@07` |
| ADMIN | `yasser` | `yasser@07` |
| USER | `user` | `user123` |

Les comptes sont en mémoire et leurs mots de passe sont encodés avec BCrypt.

ADMIN peut utiliser les modules de gestion. USER peut consulter le tableau de bord, l'état du stock, les alertes et l'historique des mouvements; les routes de gestion sont refusées côté serveur.

## Console H2 de développement

La console H2 est désactivée par défaut. Pour l'activer, lancer l'application avec le profil `dev` :

```powershell
.\mvnw.cmd 'spring-boot:run' '-Dspring-boot.run.profiles=dev'
```

Elle est alors disponible à `http://localhost:8080/h2-console` et réservée à ADMIN; les exceptions CSRF et iframe ne concernent que cette console de développement.

## Modules

- Fournisseurs
- Produits, catégories et unités
- Services bénéficiaires
- Bons de livraison
- Bons de sortie
- Stock, inventaire et historique des mouvements
- Tableau de bord

## Construction et lancement du JAR sous Windows

Ouvrir PowerShell à la racine du projet. Pour effectuer une construction propre et exécuter toute la suite de tests :

```powershell
.\mvnw.cmd '-ntp' 'clean' 'verify'
```

Le JAR exécutable est créé dans `target\gestion-stock-0.0.1-SNAPSHOT.jar`. Le lancer depuis la racine du projet :

```powershell
java -jar '.\target\gestion-stock-0.0.1-SNAPSHOT.jar'
```

L'application est disponible à `http://localhost:8080`. La base H2 fichier est créée sous `data\invio`, relativement au répertoire courant, et conserve les données après redémarrage. Le démarrage migre les anciens documents et mouvements vers le modèle documentaire dédié.

Ces identifiants sont destinés à la démonstration locale. Modifiez les comptes dans `SecurityConfig.java` avant tout déploiement non local.

Note: Hosted on Render free tier. Initial load may take 60 seconds for the server to wake up.
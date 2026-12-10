# Service SOAP Java avec Apache CXF

Le service expose deux opérations. `SayHello` renvoie une salutation et
`FindPerson` renvoie une fiche de démonstration avec l’identifiant demandé.
CXF génère les WSDL et JAXB convertit les objets `Person` en XML.

## Prérequis et lancement

Utiliser un JDK 17 ou supérieur et Maven 3.9.

```bash
mvn verify
mvn exec:java
```

Le serveur Jetty embarqué publie les deux endpoints sur la boucle locale.

| Endpoint | WSDL | Authentification SOAP |
| --- | --- | --- |
| `/services/hello` | <http://localhost:8080/services/hello?wsdl> | Aucune |
| `/services/hello-secure` | <http://localhost:8080/services/hello-secure?wsdl> | WS-Security UsernameToken |

Sur la machine Cloud, utiliser le port 3000 pour éviter le port réservé 8080.

```bash
mvn -Dsoap.port=3000 exec:java
```

## Appeler le service

Dans un autre terminal, lancer le client Java. Ajouter `-Dsoap.port=3000`
si le serveur a été démarré sur ce port.

```bash
mvn -Dexec.mainClass=com.acme.cxf.client.ClientDemo exec:java
```

Résultat attendu.

```text
Bonjour, ClientJava
P-777 — Ada Lovelace, 36 ans
```

Dans SoapUI, créer un projet SOAP à partir du WSDL souhaité et générer les requêtes
exemples. Pour `SayHello`, renseigner `name` avec `Karim`. Pour `FindPerson`,
renseigner `id` avec `P-777`.

Pour l’endpoint avec authentification, créer une configuration WS-Security
sortante de type UsernameToken. Renseigner `student` comme identifiant,
`secret123` comme mot de passe et sélectionner le type `PasswordText`.
Appliquer la configuration à la requête. L’absence de jeton ou un mot de passe
incorrect produit une SOAP Fault. La consultation du WSDL reste publique.

L’endpoint `hello-secure` utilise HTTP et des identifiants de démonstration.
Réserver cette configuration à la boucle locale. Pour un déploiement, utiliser
HTTPS et un stockage de secrets adapté.

## Tests d’intégration

`mvn verify` démarre un serveur local pour contrôler la lecture des WSDL,
les deux opérations, la conversion XML de `Person`, l’acceptation d’un jeton
valide et le rejet des requêtes sans jeton ou avec un mot de passe incorrect.

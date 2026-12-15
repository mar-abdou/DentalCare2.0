# DentalPro — Modules Authentification et Patient

## Présentation

DentalPro est une application de bureau Java destinée à la gestion des patients d’un cabinet dentaire. Le présent projet pédagogique se concentre sur deux modules :

- l’authentification, la session et le profil de l’utilisateur connecté ;
- la gestion administrative et médicale des patients.

L’application utilise Swing pour l’interface graphique, JDBC pour l’accès à MySQL et un contexte d’application léger pour assembler les composants. Les cas d’utilisation décrits dans la présentation fonctionnelle sont traduits en contrats de services, puis en contrôleurs, dépôts et écrans.

## Périmètre fonctionnel

### Module Authentification

Le module permet à un utilisateur de :

- se connecter avec un identifiant et un mot de passe ;
- consulter les informations de sa session ;
- se déconnecter ;
- consulter et modifier son propre profil ;
- changer son mot de passe.

L’authentification suit le scénario suivant :

1. `LoginFormValidator` contrôle les champs du formulaire.
2. `UserRepo` recherche le compte à partir du login normalisé.
3. `PasswordEncoder` compare le mot de passe saisi au hash BCrypt enregistré.
4. `RoleRepo` charge le rôle et les privilèges associés.
5. `AuthService` crée un `UserPrincipal` sans exposer le mot de passe.
6. La date de dernière connexion est mise à jour.

Les erreurs de validation sont retournées par champ. Un login inconnu ou un mot de passe incorrect produit volontairement le même message afin de ne pas révéler l’existence d’un compte.

#### Contrats de service

`AuthService` expose les cas d’utilisation principaux :

```java
AuthResult authenticate(AuthRequest request);
void logout();
UserPrincipal getCurrentPrincipal();
UserProfileDto getCurrentProfile();
UserProfileDto updateCurrentProfile(UserProfileUpdateRequest request);
void changePassword(PasswordChangeRequest request);
```

Services associés :

```java
Map<String, String> LoginFormValidator.validate(AuthRequest request);
String PasswordEncoder.encode(CharSequence rawPassword);
boolean PasswordEncoder.matches(CharSequence rawPassword, String encodedPassword);
```

### Module Patient

Le module Patient est destiné au personnel opérationnel du cabinet :

- `Staff`, acteur général ;
- `Médecin`, spécialisation de `Staff` ;
- `Secrétaire`, spécialisation de `Staff`.

Conformément à la règle métier retenue, l’administrateur n’est pas un acteur du module Patient. Son rôle concerne la création des cabinets, l’organisation du staff, les comptes utilisateurs, les rôles, les affectations et les privilèges. Ces fonctions d’administration ne font pas partie du périmètre implémenté dans ce dépôt.

Le personnel autorisé peut :

- consulter, rechercher, trier, regrouper et paginer les patients ;
- enregistrer un nouveau patient ;
- consulter et modifier une fiche patient ;
- supprimer un patient ;
- consulter et modifier le dossier médical initial ;
- gérer le référentiel des antécédents ;
- associer des antécédents actifs à un patient.

#### Responsabilité des services

| Service | Responsabilité |
| --- | --- |
| `PatientService` | Consultation, recherche, pagination, tri, regroupement, modification et suppression des patients |
| `PatientRegistrationService` | Création transactionnelle d’un patient, de son dossier initial et de ses associations d’antécédents |
| `PatientFormValidator` | Validation des formulaires de création et de modification |
| `DossierMedicalService` | Consultation, création initiale et modification du dossier médical |
| `AntecedentService` | Gestion du référentiel et des associations entre patients et antécédents |

`PatientRegistrationService` sert uniquement à la création complète d’un patient :

```java
PatientDetailsDto register(PatientCreateRequest request);
```

La modification d’un patient passe par :

```java
PatientDetailsDto PatientService.update(PatientUpdateRequest request);
```

Cette séparation évite de recréer le dossier médical lors d’une simple mise à jour de la fiche administrative.

#### Enregistrement transactionnel d’un patient

L’opération `register(...)` exécute les traitements suivants dans une même transaction JDBC :

1. validation du formulaire ;
2. résolution des antécédents actifs sélectionnés ;
3. création de la fiche patient ;
4. création du dossier médical initial ;
5. association des antécédents au patient ;
6. validation de la transaction si toutes les opérations réussissent ;
7. annulation complète en cas d’erreur.

## Relations entre cas d’utilisation

Les diagrammes emploient les relations UML suivantes :

- `<<include>>` indique un traitement obligatoire appelé par le cas principal. Par exemple, se connecter inclut la validation de la requête, la recherche du compte, la vérification du mot de passe et le chargement des droits ;
- `<<extend>>` indique un comportement conditionnel. Par exemple, l’affichage des erreurs par champ intervient seulement lorsque la validation échoue ;
- la généralisation représente l’héritage entre acteurs, notamment `Médecin` et `Secrétaire` qui spécialisent `Staff`.

Les sources PlantUML sont disponibles dans :

- `docs/diagrammes/use-case-authentification.puml` ;
- `docs/diagrammes/use-case-patient.puml`.

## Architecture technique

Le projet applique une architecture en couches :

```text
Interface Swing
    ↓
Contrôleurs
    ↓
Services et validation métier
    ↓
Repositories JDBC
    ↓
Base MySQL
```

### Organisation des packages

```text
src/main/java/ma/dentalPro/
├── config/                 # Connexion JDBC et contexte d’application
├── domain/                 # Entités et énumérations métier
├── dto/                    # Requêtes et réponses échangées entre couches
├── repository/
│   ├── api/                # Contrats d’accès aux données
│   └── mySql/              # Implémentations JDBC pour MySQL
├── service/
│   ├── patient/            # Services du module Patient
│   ├── security/           # Services d’authentification
│   └── shared/             # Transactions et exceptions communes
└── ui/                     # Contrôleurs, modèles Swing, vues et composants
```

### Contexte d’application

`ApplicationContext` est un singleton qui joue le rôle d’un conteneur d’injection de dépendances simplifié. Au démarrage, il :

1. lit `application.properties` ;
2. charge les classes configurées par réflexion ;
3. ouvre une connexion JDBC partagée ;
4. construit les repositories, validateurs, services et contrôleurs ;
5. enregistre les instances par leur interface ;
6. ferme la connexion au moment de l’arrêt de la JVM.

La méthode `getBean(Class<T>)` permet au point d’entrée de récupérer le `LoginController` sans construire manuellement tout le graphe d’objets.

## Modèle de données

Le script `src/main/resources/db/schema.sql` crée la base `dentalProAuthDB` et les données de démonstration.

### Authentification et autorisation

- `utilisateurs` : identité, coordonnées, login et hash BCrypt ;
- `roles` : rôles `ADMIN`, `MEDECIN` et `SECRETAIRE` ;
- `privileges` : droits unitaires ;
- `utilisateur_roles` : rôles attribués aux utilisateurs ;
- `role_privileges` : privilèges accordés à chaque rôle ;
- `staff`, `medecins`, `secretaires` et `administrateurs` : spécialisations des profils utilisateurs.

### Patient

- `patients` : données administratives et contact d’urgence ;
- `dossiers_medicaux` : dossier initial en relation un-à-un avec le patient ;
- `antecedents` : référentiel médical ;
- `patient_antecedents` : association plusieurs-à-plusieurs.

Les clés étrangères utilisent des règles de suppression cohérentes avec le modèle. La suppression d’un patient entraîne la suppression de son dossier et de ses associations d’antécédents.

> **Point d’alignement métier** : les données d’amorçage actuelles accordent encore au rôle `ADMIN` des privilèges liés aux patients. Pour appliquer strictement le diagramme Patient, il faut retirer du rôle `ADMIN` les privilèges `PATIENT_*`, `MEDICAL_RECORD_*` et `MEDICAL_ANTECEDENT_MANAGE`, puis empêcher l’ouverture de l’espace Patient lorsque la session ne possède pas le privilège requis.

## Prérequis

- JDK 27 pour l'environnement de travail (JDK 21 également accepté par Maven) ;
- Maven 3.9 ou version compatible ;
- MySQL 8 ;
- IntelliJ IDEA ou un autre IDE Java.

Le `pom.xml` accepte les JDK 27 et 21 pour la compilation. Le JAR produit cible Java 21.

## Installation

### 1. Préparer la base MySQL

Exécuter le script :

```text
src/main/resources/db/schema.sql
```

Depuis un terminal MySQL :

```bash
mysql -u root -p < src/main/resources/db/schema.sql
```

Le script recrée les tables concernées. Il ne doit donc pas être exécuté sur une base contenant des données à conserver sans sauvegarde préalable.

### 2. Configurer la connexion

Après la construction, Maven place `application.properties` à côté du JAR dans
le dossier `target`. Ce fichier reste volontairement absent du JAR afin de
pouvoir modifier la connexion sans recompiler l’application.

Adapter les propriétés suivantes dans `target/application.properties` :

```properties
dataSource.url=jdbc:mysql://localhost:3306/dentalProAuthDB
dataSource.user=root
dataSource.pass=rootroot
```

L’application recherche la configuration dans le répertoire courant, puis à
côté du JAR. Un autre emplacement peut être imposé au lancement :

```bash
java -Ddentalpro.config=/chemin/application.properties \
     -jar target/DentalPro-Auth-1.0-SNAPSHOT.jar
```

Éviter de conserver un mot de passe réel dans le dépôt pour un déploiement hors environnement pédagogique.

### 3. Compiler

```bash
mvn clean package
```

### 4. Exécuter

Dans IntelliJ IDEA :

1. sélectionner un JDK 27 pour le projet et Maven ;
2. recharger le projet Maven ;
3. exécuter `ma.dentalPro.App` ;
4. vérifier que MySQL est démarré et que `dentalProAuthDB` existe.

## Comptes de démonstration

| Rôle | Login | Mot de passe |
| --- | --- | --- |
| Administrateur | `admin.omar` | `Admin@2025` |
| Médecin | `dr.amine` | `Medecin@2025` |
| Secrétaire | `amina.secretariat` | `Secretariat@2025` |

Ces comptes sont destinés uniquement à la démonstration locale. Les mots de passe sont stockés sous forme de hash BCrypt dans la base.

## Sécurité et règles de conception

- aucun mot de passe en clair n’est conservé en base ;
- le principal de session ne contient pas le hash du mot de passe ;
- les requêtes SQL utilisent des paramètres préparés dans la couche repository ;
- les formulaires sont validés dans la couche service ;
- les créations composées utilisent une transaction avec commit ou rollback ;
- les DTO évitent d’exposer directement les objets persistés à l’interface ;
- les rôles et privilèges sont chargés depuis la base lors de l’authentification.

Pour une mise en production, il faudrait également externaliser les secrets, utiliser un pool de connexions, ajouter une journalisation structurée, renforcer le contrôle d’autorisation dans chaque cas d’utilisation et couvrir les services par des tests automatisés.

## Sources de conception

Ce document synthétise :

- la présentation des cas d’utilisation des modules Authentification et Patient ;
- les interfaces publiques des services ;
- les diagrammes PlantUML du projet ;
- la configuration du contexte d’application ;
- le schéma SQL et les données de démonstration.

La présentation exprime le besoin fonctionnel. Le code et les contrats de services constituent la référence sur le comportement actuellement implémenté.

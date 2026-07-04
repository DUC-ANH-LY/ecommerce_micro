# ecommerce_micro

# Architect Design

https://excalidraw.com/#room=3a7df3d3e56c9b567215,ojno6SS71vhsS2d01uXMCw

- Standalon mongo (3vpus, 6G memory)
  ![alt text](images/image.png)

~5.01 requests per second (QPS) over the entire duration of the test.

- Sharding with others mongo (3vpus, 6G memory) -> not handle full text search
  ~ 3
- High load
  ![alt text](images/image-3.png)
- Can't handle other request
  -> MOngo db if too many request full text search, server full table scan despite index ( even sharding ) -> hold server for a minitues (add redis still not work)

- for full text search or search in general using elastic search

- Update to elastic search
- wrk -t4 -c100 -d30s -s search.lua http://localhost:8080
  ![alt text](images/image-4.png)
  ![alt text](images/image-5.png)

## Development Workflow & Git Conventions

To maintain code quality and consistent history across all microservices, this repository uses Git hooks and automated code formatters.

### 1. Branch Naming Convention

Before pushing branches, ensure your branch name matches the regex convention:
`^(main|master|release/...|feat/...|fix/...|chore/...|hotfix/...|docs/...|refactor/...|test/...)$`

Examples:

- `feat/add-search-indexing`
- `fix/mongodb-connection-timeout`
- `chore/upgrade-dependencies`

An invalid branch name will prevent commits via the `pre-commit` hook.

### 2. Commit Message Convention

We enforce the [Conventional Commits](https://www.conventionalcommits.org/) specification using `commitlint` on the `commit-msg` hook.

Commit message format:

```
<type>(optional scope): <description>
```

Allowed types:

- `feat`: A new feature
- `fix`: A bug fix
- `chore`: Maintenance tasks, config changes, etc.
- `docs`: Documentation changes
- `style`: Formatting, missing semi colons, etc.
- `refactor`: Code change that neither fixes a bug nor adds a feature
- `perf`: Code change that improves performance
- `test`: Adding missing tests or correcting existing tests
- `build`: Changes that affect the build system or external dependencies
- `ci`: Changes to CI configuration files and scripts

### 3. Code Formatting & Linting

When you commit, files are automatically formatted using `lint-staged`:

- **Java Files**: Formatted using **Google Java Format** via the Gradle Spotless plugin.
  - Manual check: `cd product-service && ./gradlew spotlessCheck`
  - Manual apply: `cd product-service && ./gradlew spotlessApply`
- **Other Files** (Markdown, JSON, YAML, JavaScript, Lua): Formatted using **Prettier**.
  - Manual format: `npx prettier --write .`

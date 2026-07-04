# Git Conventions & Code Linting Documentation

This document outlines the coding standards, branch naming rules, commit conventions, and linting configurations enforced in this repository.

---

## 1. Branch Naming Convention

All branch names must match the following naming convention (enforced via the `pre-commit` hook):

```regex
^(main|master|release\/[0-9]+\.[0-9]+\.[0-9]+|feat\/[a-zA-Z0-9_\-]+|fix\/[a-zA-Z0-9_\-]+|chore\/[a-zA-Z0-9_\-]+|hotfix\/[a-zA-Z0-9_\-]+|docs\/[a-zA-Z0-9_\-]+|refactor\/[a-zA-Z0-9_\-]+|test\/[a-zA-Z0-9_\-]+)$
```

### Valid Examples:

- `feat/add-search-indexing`
- `fix/mongodb-connection-timeout`
- `chore/upgrade-dependencies`
- `release/1.0.0`

### Invalid Examples (will fail pre-commit check):

- `my-feature` (missing prefix)
- `feature/add-indexing` (use `feat/` instead of `feature/`)
- `feat/add-indexing!` (contains invalid character `!`)

---

## 2. Commit Message Convention

We enforce the [Conventional Commits](https://www.conventionalcommits.org/) specification using `commitlint` on the `commit-msg` hook.

### Commit Format:

```
<type>(optional scope): <description>
```

### Allowed Types:

- `feat`: A new feature
- `fix`: A bug fix
- `chore`: Maintenance tasks, config changes, package updates
- `docs`: Documentation changes
- `style`: Formatting changes, missing semicolons (no code logic change)
- `refactor`: A code change that neither fixes a bug nor adds a feature
- `perf`: A code change that improves performance
- `test`: Adding missing tests or correcting existing tests
- `build`: Changes that affect the build system or external dependencies
- `ci`: Changes to CI configuration files and scripts
- `revert`: Reverting a previous commit

### Examples:

- `feat(product-service): add elasticsearch full text search indexing`
- `fix(redis): resolve null pointer exception when cache key is missing`
- `chore: add git convention and lint configuration`

---

## 3. Code Formatting & Linting

We use `lint-staged` along with `husky` to format and validate code automatically before committing.

### Java Files

Java source files are linted and formatted using **Google Java Format** via the Gradle Spotless plugin.

- **Staged Files**: Automatically formatted on commit.
- **Manual Check**:
  ```bash
  cd product-service
  ./gradlew spotlessCheck
  ```
- **Manual Format**:
  ```bash
  cd product-service
  ./gradlew spotlessApply
  ```

### Non-Java Files (Markdown, JSON, YAML, JavaScript, Lua)

Non-Java files are formatted using **Prettier** according to the `.prettierrc` configuration.

- **Staged Files**: Automatically formatted on commit.
- **Manual Format**:
  ```bash
  npx prettier --write .
  ```

---

## 4. Hook Architecture Reference

The git hook environment is defined at the repository root:

- **Config Files**:
  - [package.json](file:///home/ducanh/Downloads/ecommerce_micro/package.json) - Contains DevDependencies (`husky`, `commitlint`, `prettier`, `lint-staged`).
  - [commitlint.config.js](file:///home/ducanh/Downloads/ecommerce_micro/commitlint.config.js) - Rules for conventional commits.
  - [.lintstagedrc](file:///home/ducanh/Downloads/ecommerce_micro/.lintstagedrc) - Defines task execution per staged file glob pattern.
  - [.prettierrc](file:///home/ducanh/Downloads/ecommerce_micro/.prettierrc) & [.prettierignore](file:///home/ducanh/Downloads/ecommerce_micro/.prettierignore) - Formatter options.
- **Husky Hooks**:
  - [.husky/pre-commit](file:///home/ducanh/Downloads/ecommerce_micro/.husky/pre-commit) - Enforces branch name checks and runs `lint-staged`.
  - [.husky/commit-msg](file:///home/ducanh/Downloads/ecommerce_micro/.husky/commit-msg) - Enforces conventional commit message syntax.

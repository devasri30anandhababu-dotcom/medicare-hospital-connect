# Contributing to MediCare – Hospital Connect

Thank you for contributing to **MediCare – Hospital Connect**. Please follow these guidelines to keep the codebase clean and consistent.

## Development Workflow

1. Create a feature branch from `main`:
   - `feat/<short-name>` for new features
   - `fix/<short-name>` for bug fixes
   - `test/<short-name>` for automated tests
   - `docs/<short-name>` for documentation updates
   - `chore/<short-name>` for build, CI, or config maintenance
2. Keep pull requests focused on a single logical change.
3. Run the backend test suite before opening a PR:

```bash
cd backend
mvn test -B
```

## Commit & PR Title Format

Use Conventional Commits:

```text
<type>(<scope>): <concise summary>
```

Examples:
- `feat(appointments): Add slot availability check`
- `test(service): Add unit tests for NotificationService`
- `docs(api): Document pagination query parameters`

## Pull Request Checklist

- [ ] Targets the `main` branch
- [ ] Follows existing package structure and DTO record conventions
- [ ] All timestamps and duty calculations use `Asia/Kolkata` (IST)
- [ ] No secrets, tokens, or local database credentials committed
- [ ] GitHub Actions CI (`mvn test -B`) passes

## Code Review Expectations

- Keep diffs minimal and easy to review.
- Avoid unrelated formatting changes in untouched files.
- Explain any schema or API contract changes clearly in the PR summary.

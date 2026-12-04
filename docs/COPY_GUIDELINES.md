# DockerPilot User-Facing Copy Guidelines

## Purpose

Interface copy exists to help people complete a task. It must not explain how
the application is implemented, narrate system behavior, or create a technical
persona for the product.

## Rules

1. **Describe the user's goal, not the system.**
   Good: `登录以继续。`
   Avoid: `使用管理员凭据进入 DockerPilot 运行控制台。`

2. **Hide implementation details.**
   Do not expose tokens, protocols, polling intervals, socket names, internal
   services, or architecture explanations unless the user must act on them.
   Avoid: `会话由短期 JWT 保护，每 10 秒同步一次宿主状态。`

3. **Do not narrate ordinary software behavior.**
   Controls should make behavior obvious. Do not add a sentence to explain
   what the interface already communicates.

4. **Use one explanation only where it prevents a mistake.**
   Security and destructive-action warnings remain when they tell the user
   what will happen and how to proceed.

5. **Use domain terms only when they are part of the task.**
   `容器`, `镜像`, `Compose`, and `数据卷` are valid because users manage these
   objects. `RUNTIME OVERVIEW`, `ENGINE LINK`, and `DOCKER SOCKET` are internal
   framing and should not appear in the interface.

6. **Keep the tone direct and calm.**
   Avoid slogans, inflated metaphors, numbered system labels, and phrases that
   sound like an AI describing its own capabilities.

## Review Checklist

- Can this sentence be removed without losing an instruction or decision?
- Does it describe implementation rather than a user action or result?
- Does it repeat the page title, button label, or visible state?
- Would a user outside the development team understand why it is here?
- Does an error explain what the user can do next without exposing internals?

## Enforcement

Run:

```bash
npm run check:copy
```

The check rejects previously identified implementation narration and
decorative technical labels. Production builds also run this check before
Vite starts.

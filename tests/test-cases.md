# Test Cases — Short Video Agent v1.0

1. Open the app and verify dashboard renders offline after cache installation.
2. Create a video and verify it appears on Dashboard and Production.
3. Edit workspace fields, save and reload to verify persistence.
4. Complete a stage and verify next stage becomes active.
5. Attempt out-of-order stage completion; it must be blocked.
6. Verify owner script/final approval/publishing stages cannot be self-completed.
7. Submit daily and weekly plans with Bengali and English digits; verify approval request.
8. Approve/reject plan and verify audit history.
9. Verify task dependencies.
10. Add team member, set vacant role and verify hiring list.
11. Generate report and verify values come from local records.
12. Export and import JSON backup.
13. Verify AI adapter does not claim connected AI.
14. Verify no publishing action is available.

Limitations: no AI transport, external publishing, analytics connector, video editor/rendering. LocalStorage persistence only. Capacitor native project must be generated during APK build.

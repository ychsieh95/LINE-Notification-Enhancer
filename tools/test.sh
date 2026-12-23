#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source tools/java-env.sh
mkdir -p build/intermediates/tests
"${JAVA_BIN}javac" --release 17 -d build/intermediates/tests app/src/main/java/cc/holey/linenotificationenhancer/AutoClear.java app/src/main/java/cc/holey/linenotificationenhancer/MessageBuffer.java app/src/main/java/cc/holey/linenotificationenhancer/TimestampStyles.java app/src/main/java/cc/holey/linenotificationenhancer/ModeIconStyles.java app/src/main/java/cc/holey/linenotificationenhancer/ModeIconPositions.java app/src/main/java/cc/holey/linenotificationenhancer/ModeMenuMotions.java app/src/main/java/cc/holey/linenotificationenhancer/NotificationActions.java app/src/main/java/cc/holey/linenotificationenhancer/RowGestures.java app/src/main/java/cc/holey/linenotificationenhancer/SwipeDecisions.java app/src/main/java/cc/holey/linenotificationenhancer/ConversationBackup.java app/src/main/java/cc/holey/linenotificationenhancer/DemoFixtures.java app/src/main/java/cc/holey/linenotificationenhancer/StickerUrls.java app/src/main/java/cc/holey/linenotificationenhancer/CallRules.java app/src/main/java/cc/holey/linenotificationenhancer/TruncatedMessages.java app/src/main/java/cc/holey/linenotificationenhancer/OsVersions.java app/src/main/java/cc/holey/linenotificationenhancer/PhoneMakers.java app/src/main/java/cc/holey/linenotificationenhancer/Contributions.java app/src/main/java/cc/holey/linenotificationenhancer/AppLockRules.java tests/MessageBufferTest.java tests/StickerUrlsTest.java tests/ConversationBackupTest.java tests/DemoFixturesTest.java tests/CallRulesTest.java tests/ModeMenuMotionsTest.java tests/RowGesturesTest.java tests/SwipeDecisionsTest.java tests/NotificationActionsTest.java tests/TruncatedMessagesTest.java tests/OsVersionsTest.java tests/PhoneMakersTest.java tests/ContributionsTest.java app/src/main/java/cc/holey/linenotificationenhancer/PendingDownloads.java tests/AppLockRulesTest.java tests/PendingDownloadsTest.java
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.MessageBufferTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.ConversationBackupTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.DemoFixturesTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.StickerUrlsTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.OsVersionsTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.PhoneMakersTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.CallRulesTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.ModeMenuMotionsTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.RowGesturesTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.SwipeDecisionsTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.NotificationActionsTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.TruncatedMessagesTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.ContributionsTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.AppLockRulesTest
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.PendingDownloadsTest
"${JAVA_BIN}javac" --release 17 -d build/intermediates/tests app/src/main/java/cc/holey/linenotificationenhancer/UpdateHistory.java tests/UpdateHistoryTest.java
"${JAVA_BIN}java" -ea -cp build/intermediates/tests cc.holey.linenotificationenhancer.UpdateHistoryTest

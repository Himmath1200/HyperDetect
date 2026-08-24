import 'package:flutter_test/flutter_test.dart';

import 'package:hyperdetect/main.dart';

void main() {
  testWidgets('shows the configuration notice when Firebase is absent',
      (WidgetTester tester) async {
    // The app is built to stay launchable without Firebase, so this is the
    // state a fresh clone actually starts in — worth asserting rather than
    // assuming. The message has to name the fix, not just the failure.
    await tester.pumpWidget(
      const HyperDetectApp(bootError: 'no Firebase app configured'),
    );
    await tester.pump();

    expect(find.text('Firebase is not configured'), findsOneWidget);
    expect(find.textContaining('flutterfire configure'), findsOneWidget);
    expect(find.text('no Firebase app configured'), findsOneWidget);
  });
}

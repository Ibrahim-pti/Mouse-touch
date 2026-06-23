// Basic smoke test for AirMouse Pro.
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:airmouse_pro/main.dart';

void main() {
  testWidgets('App boots without crashing', (WidgetTester tester) async {
    await tester.pumpWidget(const AirMouseApp(seenOnboarding: false));
    await tester.pump();
    expect(find.byType(MaterialApp), findsOneWidget);
  });
}

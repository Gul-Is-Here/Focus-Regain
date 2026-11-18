import 'package:flutter_test/flutter_test.dart';
import 'package:regain_app/data/repositories/review_prompt.dart';
import 'package:regain_app/data/repositories/settings_repository.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  test('asks for a rating once, after a 7-day streak', () async {
    SharedPreferences.setMockInitialValues({});
    final settings = SettingsRepository(await SharedPreferences.getInstance());
    var asked = 0;
    final prompt = ReviewPrompt(settings, () async => asked++);

    await prompt.onStreak(6);
    expect(asked, 0);
    await prompt.onStreak(7);
    expect(asked, 1);
    await prompt.onStreak(12);
    expect(asked, 1);
    expect(settings.reviewAsked, isTrue);
  });

  test('a failing store still counts as asked', () async {
    SharedPreferences.setMockInitialValues({});
    final settings = SettingsRepository(await SharedPreferences.getInstance());
    await ReviewPrompt(
      settings,
      () async => throw Exception('no store'),
    ).onStreak(7);
    expect(settings.reviewAsked, isTrue);
  });
}

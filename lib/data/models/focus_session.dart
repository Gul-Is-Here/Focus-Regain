/// A focus session: [packages] are blocked from [startedAt] until [endsAt].
class FocusSession {
  const FocusSession({
    required this.startedAt,
    required this.endsAt,
    required this.packages,
    required this.strict,
    this.endedAt,
    this.round = 1,
    this.rounds = 1,
    this.breakMinutes = 0,
  });

  factory FocusSession.fromJson(Map<String, Object?> json) => FocusSession(
    startedAt: _time(json['startedAt']!),
    endsAt: _time(json['endsAt']!),
    packages: {for (final p in json['packages']! as List) p as String},
    strict: json['strict'] as bool? ?? false,
    endedAt: json['endedAt'] == null ? null : _time(json['endedAt']!),
    round: (json['round'] as num?)?.toInt() ?? 1,
    rounds: (json['rounds'] as num?)?.toInt() ?? 1,
    breakMinutes: (json['breakMinutes'] as num?)?.toInt() ?? 0,
  );

  final DateTime startedAt;
  final DateTime endsAt;
  final Set<String> packages;

  /// Strict sessions can't be stopped early.
  final bool strict;

  /// Null while running.
  final DateTime? endedAt;

  /// Pomodoro: round [round] of [rounds], [breakMinutes] off between rounds.
  /// A plain session is round 1 of 1.
  final int round;
  final int rounds;
  final int breakMinutes;

  Duration get planned => endsAt.difference(startedAt);

  bool get completed => endedAt != null && !endedAt!.isBefore(endsAt);

  /// Time actually spent focused.
  Duration get focused => (endedAt ?? DateTime.now()).difference(startedAt);

  static DateTime _time(Object ms) =>
      DateTime.fromMillisecondsSinceEpoch((ms as num).toInt());
}

import 'package:flutter/widgets.dart';

abstract final class FitnetLayout {
  static const double maxContentWidth = 1280;
  static const double leftRailWidth = 280;
  static const double rightRailWidth = 320;
  static const double columnGap = 32;
  static const EdgeInsets pagePadding = EdgeInsets.fromLTRB(12, 12, 12, 24);
}

abstract final class FitnetBreakpoints {
  static const double compact = 560;
  static const double adminTableAsCards = 720;
  static const double adminShellWide = 980;

  static bool isCompactWidth(double w) => w < compact;
  static bool useAdminCards(double w) => w < adminTableAsCards;

  static EdgeInsets pagePaddingInsets(double width) {
    final c = isCompactWidth(width);
    return EdgeInsets.fromLTRB(c ? 16 : 24, c ? 8 : 24, c ? 16 : 24, c ? 20 : 24);
  }
}

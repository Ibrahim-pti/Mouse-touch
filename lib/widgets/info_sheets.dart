import 'package:flutter/material.dart';

import '../l10n/strings_ku.dart';
import '../theme/app_theme.dart';

/// Bottom sheet that explains every gesture (replaces the "Accessibility
/// Control Guide" dialog from the original design).
void showGuideSheet(BuildContext context) {
  _showSheet(
    context,
    title: L.guideTitle,
    child: Column(
      children: const [
        _GuideRow('👆', L.gPoint, L.gPointDesc),
        _GuideRow('🤏', L.gScrollDown, L.gScrollDownDesc),
        _GuideRow('🤏', L.gScrollUp, L.gScrollUpDesc),
        _GuideRow('🤏', L.gClick, L.gClickDesc),
        _GuideRow('🤏', L.gLong, L.gLongDesc),
        _GuideRow('🖐️', L.gLike, L.gLikeDesc),
        _GuideRow('✊', L.gBack, L.gBackDesc),
      ],
    ),
    actionLabel: L.gotIt,
  );
}

/// Privacy policy sheet (camera + accessibility usage), Kurdish.
void showPrivacySheet(BuildContext context) {
  _showSheet(
    context,
    title: L.privacyTitle,
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: const [
        Text(L.privacyIntro,
            style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
        SizedBox(height: 16),
        _PolicySection(L.privacyCamTitle, L.privacyCamBody),
        SizedBox(height: 16),
        _PolicySection(L.privacyA11yTitle, L.privacyA11yBody),
      ],
    ),
    actionLabel: L.close,
  );
}

void _showSheet(
  BuildContext context, {
  required String title,
  required Widget child,
  required String actionLabel,
}) {
  showModalBottomSheet(
    context: context,
    backgroundColor: AppColors.surface,
    isScrollControlled: true,
    shape: const RoundedRectangleBorder(
      borderRadius: BorderRadius.vertical(top: Radius.circular(28)),
    ),
    builder: (ctx) => Padding(
      padding: const EdgeInsets.fromLTRB(24, 18, 24, 28),
      child: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Center(
              child: Container(
                width: 44,
                height: 5,
                decoration: BoxDecoration(
                  color: AppColors.surfaceAlt,
                  borderRadius: BorderRadius.circular(4),
                ),
              ),
            ),
            const SizedBox(height: 18),
            Text(title,
                style: const TextStyle(
                    fontSize: 22, fontWeight: FontWeight.bold)),
            const SizedBox(height: 18),
            child,
            const SizedBox(height: 22),
            SizedBox(
              height: 52,
              child: ElevatedButton(
                style: ElevatedButton.styleFrom(
                  backgroundColor: AppColors.primary,
                  shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(16)),
                ),
                onPressed: () => Navigator.pop(ctx),
                child: Text(actionLabel,
                    style: const TextStyle(
                        fontSize: 16, fontWeight: FontWeight.bold)),
              ),
            ),
          ],
        ),
      ),
    ),
  );
}

class _GuideRow extends StatelessWidget {
  final String emoji;
  final String title;
  final String desc;
  const _GuideRow(this.emoji, this.title, this.desc);

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 16),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(emoji, style: const TextStyle(fontSize: 26)),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(title,
                    style: const TextStyle(
                        fontWeight: FontWeight.bold,
                        fontSize: 15,
                        color: AppColors.accent)),
                const SizedBox(height: 4),
                Text(desc,
                    style: const TextStyle(
                        color: AppColors.textMuted, height: 1.5)),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _PolicySection extends StatelessWidget {
  final String title;
  final String body;
  const _PolicySection(this.title, this.body);

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(title,
            style: const TextStyle(
                color: AppColors.success,
                fontWeight: FontWeight.bold,
                fontSize: 15)),
        const SizedBox(height: 6),
        Text(body,
            style: const TextStyle(
                color: AppColors.textPrimary, height: 1.6)),
      ],
    );
  }
}

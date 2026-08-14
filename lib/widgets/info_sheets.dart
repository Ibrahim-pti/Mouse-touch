import 'package:flutter/material.dart';

import '../l10n/strings_ku.dart';
import '../theme/app_theme.dart';

/// Bottom sheet that explains every gesture with modern emoji cards.
void showGuideSheet(BuildContext context) {
  _showSheet(
    context,
    title: L.guideTitle,
    child: Column(
      children: const [
        _GuideRow('👆', L.gPoint, L.gPointDesc, AppColors.primaryGlow),
        _GuideRow('❤️', L.gLike, L.gLikeDesc, AppColors.likeHeart),
        _GuideRow('⬇️', L.gScrollDown, L.gScrollDownDesc, AppColors.accent),
        _GuideRow('⬆️', L.gScrollUp, L.gScrollUpDesc, AppColors.accent),
        _GuideRow('↔️', L.gSwipe, L.gSwipeDesc, AppColors.accentAlt),
        _GuideRow('🎙️', L.gVoice, L.gVoiceDesc, AppColors.secondary),
        _GuideRow('👁️', L.gPause, L.gPauseDesc, AppColors.warning),
        _GuideRow('🖐️', L.gClick, L.gClickDesc, AppColors.success),
        _GuideRow('✊', L.gBack, L.gBackDesc, AppColors.danger),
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
        Text(
          L.privacyIntro,
          style: TextStyle(
            fontWeight: FontWeight.bold,
            fontSize: 15,
            color: AppColors.textPrimary,
          ),
        ),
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
    backgroundColor: AppColors.bgSurface,
    isScrollControlled: true,
    shape: const RoundedRectangleBorder(
      borderRadius: BorderRadius.vertical(top: Radius.circular(28)),
      side: BorderSide(color: AppColors.borderGlass),
    ),
    builder: (ctx) => Padding(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 32),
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
                  color: AppColors.borderGlass,
                  borderRadius: BorderRadius.circular(4),
                ),
              ),
            ),
            const SizedBox(height: 18),
            Text(
              title,
              style: const TextStyle(
                fontSize: 20,
                fontWeight: FontWeight.w800,
                color: AppColors.textPrimary,
              ),
            ),
            const SizedBox(height: 18),
            child,
            const SizedBox(height: 22),
            SizedBox(
              height: 54,
              child: ElevatedButton(
                style: ElevatedButton.styleFrom(
                  backgroundColor: AppColors.primary,
                  foregroundColor: Colors.white,
                  elevation: 0,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(16),
                  ),
                ),
                onPressed: () => Navigator.pop(ctx),
                child: Text(
                  actionLabel,
                  style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w800),
                ),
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
  final Color accentColor;
  const _GuideRow(this.emoji, this.title, this.desc, this.accentColor);

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: AppColors.bgSurfaceElevated,
        borderRadius: BorderRadius.circular(18),
        border: Border.all(color: AppColors.borderGlass),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            padding: const EdgeInsets.all(10),
            decoration: BoxDecoration(
              color: accentColor.withValues(alpha: 0.15),
              borderRadius: BorderRadius.circular(14),
            ),
            child: Text(emoji, style: const TextStyle(fontSize: 22)),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: TextStyle(
                    fontWeight: FontWeight.bold,
                    fontSize: 14,
                    color: accentColor,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  desc,
                  style: const TextStyle(
                    color: AppColors.textSecondary,
                    fontSize: 12,
                    height: 1.4,
                  ),
                ),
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
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: AppColors.bgSurfaceElevated,
        borderRadius: BorderRadius.circular(18),
        border: Border.all(color: AppColors.borderGlass),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            style: const TextStyle(
              color: AppColors.success,
              fontWeight: FontWeight.bold,
              fontSize: 14,
            ),
          ),
          const SizedBox(height: 6),
          Text(
            body,
            style: const TextStyle(
              color: AppColors.textSecondary,
              fontSize: 12,
              height: 1.5,
            ),
          ),
        ],
      ),
    );
  }
}


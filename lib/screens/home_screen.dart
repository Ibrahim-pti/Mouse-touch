import 'dart:async';
import 'package:flutter/material.dart';

import '../l10n/strings_ku.dart';
import '../services/native_bridge.dart';
import '../theme/app_theme.dart';
import '../widgets/info_sheets.dart';
import '../widgets/permission_tile.dart';
import 'settings_screen.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> with WidgetsBindingObserver {
  AppStatus _status = AppStatus.empty;
  Timer? _poll;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _refresh();
    // Keep the permission badges + running state fresh.
    _poll = Timer.periodic(const Duration(seconds: 2), (_) => _refresh());
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) _refresh();
  }

  @override
  void dispose() {
    _poll?.cancel();
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  Future<void> _refresh() async {
    try {
      final s = await NativeBridge.instance.status();
      if (mounted) setState(() => _status = s);
    } catch (_) {/* channel not ready yet */}
  }

  Future<void> _toggle() async {
    if (_status.running) {
      await NativeBridge.instance.stopTracking();
    } else {
      if (!_status.allGranted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text(L.homeNeedPerms)),
        );
        return;
      }
      await NativeBridge.instance.startTracking();
    }
    await Future.delayed(const Duration(milliseconds: 400));
    _refresh();
  }

  @override
  Widget build(BuildContext context) {
    final running = _status.running;
    return Scaffold(
      body: SafeArea(
        child: RefreshIndicator(
          onRefresh: _refresh,
          child: ListView(
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 40),
            children: [
              _header(),
              const SizedBox(height: 28),
              _powerButton(running),
              const SizedBox(height: 12),
              Center(
                child: Text(
                  running ? L.homeActive : L.homeInactive,
                  style: TextStyle(
                    color: running ? AppColors.success : AppColors.textMuted,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
              const SizedBox(height: 28),
              _sectionTitle(L.permTitle),
              const SizedBox(height: 12),
              _permissions(),
              const SizedBox(height: 24),
              _actionsRow(),
            ],
          ),
        ),
      ),
    );
  }

  Widget _header() {
    return Row(
      children: [
        Container(
          width: 46,
          height: 46,
          decoration: BoxDecoration(
            gradient: AppTheme.gradient,
            borderRadius: BorderRadius.circular(14),
          ),
          child: const Icon(Icons.gesture, color: Colors.white),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: const [
              Text(L.appName,
                  style: TextStyle(
                      fontSize: 20, fontWeight: FontWeight.bold)),
              SizedBox(height: 2),
              Text(L.tagline,
                  style: TextStyle(fontSize: 12, color: AppColors.textMuted)),
            ],
          ),
        ),
        IconButton(
          onPressed: () => Navigator.push(context,
              MaterialPageRoute(builder: (_) => const SettingsScreen())),
          icon: const Icon(Icons.settings_outlined, color: AppColors.textMuted),
        ),
      ],
    );
  }

  Widget _powerButton(bool running) {
    return Center(
      child: GestureDetector(
        onTap: _toggle,
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 300),
          width: 200,
          height: 200,
          decoration: BoxDecoration(
            shape: BoxShape.circle,
            gradient: running
                ? const LinearGradient(
                    colors: [AppColors.success, Color(0xFF00B0FF)])
                : AppTheme.gradient,
            boxShadow: [
              BoxShadow(
                color: (running ? AppColors.success : AppColors.primary)
                    .withValues(alpha: 0.45),
                blurRadius: 40,
                spreadRadius: 4,
              ),
            ],
          ),
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Icon(running ? Icons.stop_rounded : Icons.power_settings_new,
                  size: 64, color: Colors.white),
              const SizedBox(height: 8),
              Text(
                running ? L.homeStop : L.homeStart,
                style: const TextStyle(
                    color: Colors.white,
                    fontSize: 16,
                    fontWeight: FontWeight.bold),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _permissions() {
    return Column(
      children: [
        PermissionTile(
          icon: Icons.camera_alt_outlined,
          title: L.permCamera,
          desc: L.permCameraDesc,
          granted: _status.camera,
          onFix: () async {
            await NativeBridge.instance.requestCamera();
            _refresh();
          },
        ),
        PermissionTile(
          icon: Icons.layers_outlined,
          title: L.permOverlay,
          desc: L.permOverlayDesc,
          granted: _status.overlay,
          onFix: () => NativeBridge.instance.openOverlaySettings(),
        ),
        PermissionTile(
          icon: Icons.accessibility_new,
          title: L.permAccessibility,
          desc: L.permAccessibilityDesc,
          granted: _status.accessibility,
          onFix: () => NativeBridge.instance.openAccessibilitySettings(),
        ),
        PermissionTile(
          icon: Icons.notifications_none,
          title: L.permNotifications,
          desc: L.permNotificationsDesc,
          granted: _status.notifications,
          onFix: () async {
            await NativeBridge.instance.requestNotifications();
            _refresh();
          },
        ),
      ],
    );
  }

  Widget _actionsRow() {
    return Row(
      children: [
        Expanded(
          child: _actionCard(Icons.menu_book_outlined, L.homeGuide,
              () => showGuideSheet(context)),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: _actionCard(Icons.privacy_tip_outlined, L.homePrivacy,
              () => showPrivacySheet(context)),
        ),
      ],
    );
  }

  Widget _actionCard(IconData icon, String label, VoidCallback onTap) {
    return InkWell(
      borderRadius: BorderRadius.circular(18),
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 20),
        decoration: BoxDecoration(
          color: AppColors.surface,
          borderRadius: BorderRadius.circular(18),
          boxShadow: AppTheme.softShadow,
        ),
        child: Column(
          children: [
            Icon(icon, color: AppColors.accent),
            const SizedBox(height: 8),
            Text(label,
                textAlign: TextAlign.center,
                style: const TextStyle(fontWeight: FontWeight.w600)),
          ],
        ),
      ),
    );
  }

  Widget _sectionTitle(String t) => Align(
        alignment: Alignment.centerRight,
        child: Text(t,
            style: const TextStyle(
                fontSize: 18, fontWeight: FontWeight.bold)),
      );
}

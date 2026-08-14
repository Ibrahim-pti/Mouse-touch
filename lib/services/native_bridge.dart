import 'package:flutter/services.dart';

/// Single point of contact with the Android (Kotlin) layer.
///
/// Mirrors the methods handled in `MainActivity.kt` over the
/// `com.airmouse.pro/control` MethodChannel.
class NativeBridge {
  NativeBridge._();
  static final NativeBridge instance = NativeBridge._();

  static const MethodChannel _channel =
      MethodChannel('com.airmouse.pro/control');

  /// Snapshot of every permission + whether tracking is currently running.
  Future<AppStatus> status() async {
    final map = await _channel.invokeMapMethod<String, dynamic>('status');
    return AppStatus.fromMap(map ?? const {});
  }

  Future<Map<String, dynamic>> getPrefs() async {
    final map = await _channel.invokeMapMethod<String, dynamic>('getPrefs');
    return map ?? <String, dynamic>{};
  }

  Future<void> setPref(String key, Object value) =>
      _channel.invokeMethod('setPref', {'key': key, 'value': value});

  Future<void> requestCamera() => _channel.invokeMethod('requestCamera');
  Future<void> requestMicrophone() => _channel.invokeMethod('requestMicrophone');
  Future<void> requestNotifications() =>
      _channel.invokeMethod('requestNotifications');
  Future<void> openOverlaySettings() =>
      _channel.invokeMethod('openOverlaySettings');
  Future<void> openAccessibilitySettings() =>
      _channel.invokeMethod('openAccessibilitySettings');

  Future<bool> startTracking() async =>
      (await _channel.invokeMethod<bool>('startTracking')) ?? false;
  Future<bool> stopTracking() async =>
      (await _channel.invokeMethod<bool>('stopTracking')) ?? false;
}

class AppStatus {
  final bool camera;
  final bool microphone;
  final bool overlay;
  final bool accessibility;
  final bool notifications;
  final bool running;

  const AppStatus({
    required this.camera,
    required this.microphone,
    required this.overlay,
    required this.accessibility,
    required this.notifications,
    required this.running,
  });

  bool get allGranted => camera && overlay && accessibility;

  factory AppStatus.fromMap(Map<String, dynamic> m) => AppStatus(
        camera: m['camera'] == true,
        microphone: m['microphone'] == true,
        overlay: m['overlay'] == true,
        accessibility: m['accessibility'] == true,
        notifications: m['notifications'] == true,
        running: m['running'] == true,
      );

  static const empty = AppStatus(
    camera: false,
    microphone: false,
    overlay: false,
    accessibility: false,
    notifications: false,
    running: false,
  );
}

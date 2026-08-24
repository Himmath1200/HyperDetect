import 'dart:convert';

/// Domain types, kept structurally identical to the web console's
/// `web/src/lib/types.ts`.
///
/// This matters more than it looks: both clients read and write the same
/// Realtime Database nodes, so a field renamed on one side silently disappears
/// on the other. Where the web writes a JSON *string* (see [ScanRecord.payload]),
/// this decodes the same way.

enum ScanVerdict { normal, anomaly, inconclusive }

ScanVerdict verdictFrom(String? raw) {
  switch (raw) {
    case 'ANOMALY':
      return ScanVerdict.anomaly;
    case 'INCONCLUSIVE':
      return ScanVerdict.inconclusive;
    default:
      return ScanVerdict.normal;
  }
}

String verdictLabel(ScanVerdict v) {
  switch (v) {
    case ScanVerdict.anomaly:
      return 'ANOMALY DETECTED';
    case ScanVerdict.inconclusive:
      return 'INCONCLUSIVE';
    case ScanVerdict.normal:
      return 'NORMAL PARAMETERS';
  }
}

/// Which engine produced the detections. Never let these look alike in the UI —
/// a placeholder result and a trained-model result are not the same claim.
enum ScanBackend { onnx, gemini, demo }

ScanBackend backendFrom(String? raw) {
  switch (raw) {
    case 'onnx':
      return ScanBackend.onnx;
    case 'gemini':
      return ScanBackend.gemini;
    default:
      return ScanBackend.demo;
  }
}

String backendLabel(ScanBackend b) {
  switch (b) {
    case ScanBackend.onnx:
      return 'Trained model';
    case ScanBackend.gemini:
      return 'Gemini Vision';
    case ScanBackend.demo:
      return 'Simulated';
  }
}

class BoundingBox {
  /// All four values are normalised 0..1 against the original image.
  final double left, top, right, bottom;
  const BoundingBox(this.left, this.top, this.right, this.bottom);

  factory BoundingBox.fromMap(Map<String, dynamic> m) => BoundingBox(
        (m['left'] as num?)?.toDouble() ?? 0,
        (m['top'] as num?)?.toDouble() ?? 0,
        (m['right'] as num?)?.toDouble() ?? 0,
        (m['bottom'] as num?)?.toDouble() ?? 0,
      );

  Map<String, dynamic> toMap() =>
      {'left': left, 'top': top, 'right': right, 'bottom': bottom};

  double get width => (right - left).clamp(0, 1).toDouble();
  double get height => (bottom - top).clamp(0, 1).toDouble();
}

class Detection {
  final String label;
  final int classIndex;
  final double confidence;
  final BoundingBox box;

  const Detection({
    required this.label,
    required this.classIndex,
    required this.confidence,
    required this.box,
  });

  factory Detection.fromMap(Map<String, dynamic> m) => Detection(
        label: m['label'] as String? ?? 'unknown',
        classIndex: (m['classIndex'] as num?)?.toInt() ?? 0,
        confidence: (m['confidence'] as num?)?.toDouble() ?? 0,
        box: BoundingBox.fromMap(
          Map<String, dynamic>.from(m['box'] as Map? ?? const {}),
        ),
      );

  Map<String, dynamic> toMap() => {
        'label': label,
        'classIndex': classIndex,
        'confidence': confidence,
        'box': box.toMap(),
      };
}

class GeoTag {
  final double latitude, longitude, accuracyMeters;
  const GeoTag(this.latitude, this.longitude, this.accuracyMeters);

  factory GeoTag.fromMap(Map<String, dynamic> m) => GeoTag(
        (m['latitude'] as num?)?.toDouble() ?? 0,
        (m['longitude'] as num?)?.toDouble() ?? 0,
        (m['accuracyMeters'] as num?)?.toDouble() ?? 0,
      );

  Map<String, dynamic> toMap() => {
        'latitude': latitude,
        'longitude': longitude,
        'accuracyMeters': accuracyMeters,
      };

  String get formatted {
    final ns = latitude >= 0 ? 'N' : 'S';
    final ew = longitude >= 0 ? 'E' : 'W';
    return '${latitude.abs().toStringAsFixed(4)}° $ns, '
        '${longitude.abs().toStringAsFixed(4)}° $ew';
  }
}

class SpectralBand {
  final double wavelengthNm, reflectance;
  const SpectralBand(this.wavelengthNm, this.reflectance);

  factory SpectralBand.fromMap(Map<String, dynamic> m) => SpectralBand(
        (m['wavelengthNm'] as num?)?.toDouble() ?? 0,
        (m['reflectance'] as num?)?.toDouble() ?? 0,
      );

  Map<String, dynamic> toMap() =>
      {'wavelengthNm': wavelengthNm, 'reflectance': reflectance};
}

class MaterialCluster {
  final String name;
  final double abundance;
  const MaterialCluster(this.name, this.abundance);

  factory MaterialCluster.fromMap(Map<String, dynamic> m) => MaterialCluster(
        m['name'] as String? ?? '',
        (m['abundance'] as num?)?.toDouble() ?? 0,
      );

  Map<String, dynamic> toMap() => {'name': name, 'abundance': abundance};
}

class ScanRecord {
  final String id;
  final String ownerUid;
  final String title;
  final int createdAt;
  final ScanVerdict verdict;
  final List<Detection> detections;
  final double topConfidence;
  final String modelId;
  final int inferenceMs;
  final int bandsScanned;
  final GeoTag? geoTag;
  final List<SpectralBand> spectralSignature;
  final List<MaterialCluster> materialClusters;
  final double absorptionPeakNm;
  final double varianceScore;
  final String aiSummary;
  final bool synced;
  final ScanBackend backend;

  const ScanRecord({
    required this.id,
    required this.ownerUid,
    required this.title,
    required this.createdAt,
    required this.verdict,
    required this.detections,
    required this.topConfidence,
    required this.modelId,
    required this.inferenceMs,
    required this.bandsScanned,
    required this.geoTag,
    required this.spectralSignature,
    required this.materialClusters,
    required this.absorptionPeakNm,
    required this.varianceScore,
    required this.aiSummary,
    required this.synced,
    required this.backend,
  });

  static List<T> _list<T>(dynamic raw, T Function(Map<String, dynamic>) make) {
    if (raw is! List) return const [];
    return raw
        .whereType<Map>()
        .map((e) => make(Map<String, dynamic>.from(e)))
        .toList();
  }

  factory ScanRecord.fromMap(Map<String, dynamic> m) => ScanRecord(
        id: m['id'] as String? ?? '',
        ownerUid: m['ownerUid'] as String? ?? '',
        title: m['title'] as String? ?? 'Untitled scan',
        createdAt: (m['createdAt'] as num?)?.toInt() ?? 0,
        verdict: verdictFrom(m['verdict'] as String?),
        detections: _list(m['detections'], Detection.fromMap),
        topConfidence: (m['topConfidence'] as num?)?.toDouble() ?? 0,
        modelId: m['modelId'] as String? ?? 'hybrid',
        inferenceMs: (m['inferenceMs'] as num?)?.toInt() ?? 0,
        bandsScanned: (m['bandsScanned'] as num?)?.toInt() ?? 0,
        geoTag: m['geoTag'] is Map
            ? GeoTag.fromMap(Map<String, dynamic>.from(m['geoTag'] as Map))
            : null,
        spectralSignature: _list(m['spectralSignature'], SpectralBand.fromMap),
        materialClusters: _list(m['materialClusters'], MaterialCluster.fromMap),
        absorptionPeakNm: (m['absorptionPeakNm'] as num?)?.toDouble() ?? 0,
        varianceScore: (m['varianceScore'] as num?)?.toDouble() ?? 0,
        aiSummary: m['aiSummary'] as String? ?? '',
        synced: m['synced'] as bool? ?? false,
        backend: backendFrom(m['backend'] as String?),
      );

  /// Decodes a `scans/{uid}/{scanId}` node as the web console writes it.
  ///
  /// The full record lives in a `payload` field as a JSON **string**, not a
  /// nested object — the surrounding scalars exist only so the history list can
  /// be queried without parsing every payload.
  static ScanRecord? fromNode(Map<String, dynamic> node) {
    final payload = node['payload'];
    if (payload is String && payload.isNotEmpty) {
      try {
        final decoded = jsonDecode(payload);
        if (decoded is Map) {
          return ScanRecord.fromMap(Map<String, dynamic>.from(decoded));
        }
      } catch (_) {
        // Fall through: a corrupt payload should still yield the scalars we
        // have rather than dropping the row out of history entirely.
      }
    }
    if (node['id'] is String) return ScanRecord.fromMap(node);
    return null;
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'ownerUid': ownerUid,
        'title': title,
        'createdAt': createdAt,
        'verdict': verdict.name.toUpperCase(),
        'detections': detections.map((d) => d.toMap()).toList(),
        'topConfidence': topConfidence,
        'modelId': modelId,
        'inferenceMs': inferenceMs,
        'bandsScanned': bandsScanned,
        'geoTag': geoTag?.toMap(),
        'spectralSignature':
            spectralSignature.map((b) => b.toMap()).toList(),
        'materialClusters':
            materialClusters.map((c) => c.toMap()).toList(),
        'absorptionPeakNm': absorptionPeakNm,
        'varianceScore': varianceScore,
        'aiSummary': aiSummary,
        'synced': synced,
        'backend': backend.name,
        'localImageUrl': '',
        'remoteImageUrl': '',
      };

  /// The node shape the web console expects, payload included.
  Map<String, dynamic> toNode(String uid) => {
        'id': id,
        'ownerUid': uid,
        'title': title,
        'createdAt': createdAt,
        'verdict': verdict.name.toUpperCase(),
        'topConfidence': topConfidence,
        'modelId': modelId,
        'anomalyCount': detections.length,
        'hasImage': false,
        'latitude': geoTag?.latitude,
        'longitude': geoTag?.longitude,
        'payload': jsonEncode(toMap()),
      };
}

class OperatorProfile {
  final String uid;
  final String fullName;
  final String email;
  final String organization;
  final String role;
  final String credential;
  final int authLevel;
  final String avatarUrl;
  final List<String> interests;
  final int createdAt;

  const OperatorProfile({
    required this.uid,
    required this.fullName,
    required this.email,
    required this.organization,
    required this.role,
    required this.credential,
    required this.authLevel,
    required this.avatarUrl,
    required this.interests,
    required this.createdAt,
  });

  factory OperatorProfile.fromMap(String uid, Map<String, dynamic> m) =>
      OperatorProfile(
        uid: uid,
        fullName: m['fullName'] as String? ?? 'Operator',
        email: m['email'] as String? ?? '',
        organization: m['organization'] as String? ?? '',
        role: m['role'] as String? ?? 'Operator',
        credential:
            m['credential'] as String? ?? 'Spectral Analysis Authorization',
        authLevel: (m['authLevel'] as num?)?.toInt() ?? 1,
        avatarUrl: m['avatarUrl'] as String? ?? '',
        // RTDB drops empty arrays entirely, and records written before
        // `interests` existed never had one — so normalise rather than trust it.
        interests: (m['interests'] as List?)?.whereType<String>().toList() ??
            const [],
        createdAt: (m['createdAt'] as num?)?.toInt() ?? 0,
      );

  Map<String, dynamic> toMap() => {
        'uid': uid,
        'fullName': fullName,
        'email': email,
        'organization': organization,
        'role': role,
        'credential': credential,
        'authLevel': authLevel,
        'avatarUrl': avatarUrl,
        'interests': interests,
        'createdAt': createdAt,
      };

  OperatorProfile copyWith({
    String? fullName,
    String? organization,
    String? role,
    String? credential,
    String? avatarUrl,
    List<String>? interests,
  }) =>
      OperatorProfile(
        uid: uid,
        fullName: fullName ?? this.fullName,
        email: email,
        organization: organization ?? this.organization,
        role: role ?? this.role,
        credential: credential ?? this.credential,
        authLevel: authLevel,
        avatarUrl: avatarUrl ?? this.avatarUrl,
        interests: interests ?? this.interests,
        createdAt: createdAt,
      );
}

class ScanStats {
  final int totalScans;
  final int anomaliesDetected;
  final double averageConfidence;
  final int criticalCount;

  const ScanStats(
    this.totalScans,
    this.anomaliesDetected,
    this.averageConfidence,
    this.criticalCount,
  );

  factory ScanStats.of(List<ScanRecord> scans) {
    if (scans.isEmpty) return const ScanStats(0, 0, 0, 0);
    final anomalies =
        scans.where((s) => s.verdict == ScanVerdict.anomaly).length;
    final critical = scans.where((s) => s.topConfidence >= 0.85).length;
    final mean =
        scans.map((s) => s.topConfidence).reduce((a, b) => a + b) / scans.length;
    return ScanStats(scans.length, anomalies, mean, critical);
  }
}

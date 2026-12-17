package com.frankensosege.frankentools.measurement

enum class MeasurementQuality { GOOD, CAUTION, UNMEASURABLE }

enum class QualityReason {
    TOO_FEW_POINTS,
    LOW_VALID_RATIO,
    OUT_OF_RANGE,
    MODERATE_VALID_RATIO,
    MODERATE_POINT_COUNT,
    HIGH_DISPERSION,
}

data class QualityAssessment(
    val quality: MeasurementQuality,
    val reasons: Set<QualityReason>,
)

/** Phase 4 잠정값. Phase 6 실기기 검증 후 확정함. */
data class QualityThresholds(
    val minPoints: Int = 50,
    val minValidRatio: Float = 0.20f,
    val minDistanceMeters: Float = DepthDefaults.MIN_DEPTH_METERS,
    val maxDistanceMeters: Float = DepthDefaults.MAX_DEPTH_METERS,
    val goodPoints: Int = 200,
    val goodValidRatio: Float = 0.60f,
    val maxGoodRelativeDispersion: Float = 0.08f,
)

class MeasurementQualityEvaluator(
    private val thresholds: QualityThresholds = QualityThresholds(),
) {
    fun evaluate(
        validPoints: Int,
        validRatio: Float,
        representativeDistance: Float,
        relativeDispersion: Float,
    ): QualityAssessment {
        val blocking = buildSet {
            if (validPoints < thresholds.minPoints) add(QualityReason.TOO_FEW_POINTS)
            if (validRatio < thresholds.minValidRatio) add(QualityReason.LOW_VALID_RATIO)
            if (representativeDistance < thresholds.minDistanceMeters ||
                representativeDistance > thresholds.maxDistanceMeters
            ) {
                add(QualityReason.OUT_OF_RANGE)
            }
        }
        if (blocking.isNotEmpty()) return QualityAssessment(MeasurementQuality.UNMEASURABLE, blocking)

        val warnings = buildSet {
            if (validPoints < thresholds.goodPoints) add(QualityReason.MODERATE_POINT_COUNT)
            if (validRatio < thresholds.goodValidRatio) add(QualityReason.MODERATE_VALID_RATIO)
            if (relativeDispersion > thresholds.maxGoodRelativeDispersion) add(QualityReason.HIGH_DISPERSION)
        }
        val quality = if (warnings.isEmpty()) MeasurementQuality.GOOD else MeasurementQuality.CAUTION
        return QualityAssessment(quality, warnings)
    }
}

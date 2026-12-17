package com.frankensosege.frankentools.measurement

/** 깊이 이미지와 동일 해상도의 이진 마스크(행 우선). */
class ObjectMask(
    val width: Int,
    val height: Int,
    val pixels: BooleanArray,
) {
    init {
        require(pixels.size == width * height) { "pixels.size must equal width * height" }
    }

    val count: Int = pixels.count { it }

    fun contains(x: Int, y: Int): Boolean =
        x in 0 until width && y in 0 until height && pixels[y * width + x]
}

/** [seedX], [seedY]는 깊이 이미지 픽셀 좌표임. Phase 5에서 AI 모델용 입력(RGB 등)을 확장함. */
class SegmentationInput(
    val depth: DepthMap,
    val seedX: Int,
    val seedY: Int,
)

/** 터치 기반 Interactive Segmentation 인터페이스. 구현체는 워커 스레드에서 호출함. */
fun interface ObjectSegmenter {
    /** 대상을 찾지 못하면 null을 반환함. */
    fun segment(input: SegmentationInput): ObjectMask?
}

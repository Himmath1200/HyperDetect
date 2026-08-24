# Model assets

Drop the ONNX export here as **`hyperdetect_yolov8.onnx`** (git-ignored — model
binaries do not belong in version control).

```bash
pip install ultralytics
yolo export model=runs/detect/train/weights/best.pt format=onnx imgsz=640 opset=12
```

Then replace `labels.txt` with your model's real class names, **one per line, in
training order**. The index of each line must match the class index the model
emits, or every detection will be mislabelled.

## Without a model

`src/lib/detector.ts` HEAD-checks this path on first use. If the file is absent
it reports `ready = false` and the pipeline falls back to `demoDetect`, which
produces deterministic placeholder boxes seeded from the image dimensions.

Every view rendering those results carries a **SIMULATED** banner, so a demo run
can never be mistaken for a real inference.

## Why ONNX and not .tflite

The Android client runs the `.tflite` export of the same weights. TensorFlow
Lite has no browser runtime, so the web console uses ONNX Runtime Web. The
output tensor layout is identical either way — `[1, 4 + numClasses, numAnchors]`
with normalised `cx, cy, w, h` followed by per-class scores — so the
post-processing in both clients is the same algorithm.

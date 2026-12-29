"""Run on a portrait recording trimmed to begin with the launch mark."""
import cv2,sys
capture=cv2.VideoCapture(sys.argv[1])
fps=capture.get(cv2.CAP_PROP_FPS)
frames=0
while frames<fps*1.5:
    ok,frame=capture.read()
    if not ok: break
    h,w=frame.shape[:2]
    gray=cv2.cvtColor(frame,cv2.COLOR_BGR2GRAY)
    # Ignore system bars. A blank curtain must not interrupt the transition.
    if (gray[int(.09*h):int(.90*h)]>100).mean()<.0008:
        raise AssertionError(f"Blank frame near {frames/fps:.3f}s")
    frames+=1
if not frames or frames<fps: raise AssertionError("Missing or short recording")
print(frames,"startup frames passed")

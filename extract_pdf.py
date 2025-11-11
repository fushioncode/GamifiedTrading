from pypdf import PdfReader
p = PdfReader(r"C:\Users\Matthew.adesina\OneDrive - VFD Group\Documents\assessments\demo-app\Trove Finance Coding Assessment Exercise.pdf")
text = []
for i,page in enumerate(p.pages, start=1):
    t = page.extract_text()
    print(f"\n--- PAGE {i} ---\n")
    if t:
        print(t)
    else:
        print("(no extractable text on this page)")

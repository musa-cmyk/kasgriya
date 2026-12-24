"""Mencetak jumlah uji dan isi uji yang gagal dari laporan JUnit XML."""
import glob, sys, xml.etree.ElementTree as ET
total = gagal = 0
for f in sorted(glob.glob(sys.argv[1] + "/**/*.xml", recursive=True)):
    for t in ET.parse(f).getroot().iter("testcase"):
        total += 1
        for x in list(t.findall("failure")) + list(t.findall("error")):
            gagal += 1
            print(f"GAGAL {t.get('classname')}.{t.get('name')}\n  " + "\n  ".join((x.text or x.get("message") or "").splitlines()[:12]))
print(f"{total} uji, {gagal} gagal")

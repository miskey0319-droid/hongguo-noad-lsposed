import zipfile, shutil, sys
base, dex, asset, out = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
shutil.copy(base, out)
z = zipfile.ZipFile(out, 'a')
z.write(dex, 'classes.dex')
z.write(asset, 'assets/xposed_init')
z.close()
print('entries:', zipfile.ZipFile(out).namelist())

# R8 rules for release builds. The libraries (kotlinx.serialization, Firebase, Koin, Compose,
# Navigation) bring their own; add one here only when a release build needs it, and say why.

# Keep line numbers in stack traces (deobfuscated with the mapping, which the App Bundle carries
# for Play and the GitHub Release has as koko-<version>-mapping.txt), without the file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

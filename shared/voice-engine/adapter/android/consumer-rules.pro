# libvoiceengine's JNI entry points are named after these classes and methods (Java_dev_runleaf_voiceengine_...), and
# the library calls nothing else back by name.
-keepclasseswithmembernames,includedescriptorclasses class dev.runleaf.voiceengine.** {
    native <methods>;
}

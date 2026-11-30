DESCRIPTION = "QTI BT drivers"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://${COREBASE}/meta/files/common-licenses/\
${LICENSE};md5=801f80980d171dd6425610833a22dbe6"


inherit linux-kernel-base deploy

FILESEXTRAPATHS:prepend := "${WORKSPACE}:"
SRC_URI     =  "file://vendor/qcom/opensource/bt-kernel/"
SRC_URI    +=  "file://wlan/platform/"
SRC_URI    +=  "file://bt_dlkm"
SRC_URI    +=  "file://bt_dlkm.service"
S = "${UNPACKDIR}/vendor/qcom/opensource/bt-kernel"
DEPENDS += "virtual/kernel wlan-platform btdevicetree"

KERNEL_VERSION = "${@get_kernelversion_file("${STAGING_KERNEL_BUILDDIR}")}"
EXT_MODULES = "${@os.path.relpath("${S}", "${KERNEL_PLATFORM_PATH}")}"
INTERMEDIATE_KERNEL_PATH = "${WORKDIR}/out/${KERNEL_DEFCONFIG}"
MODULE_LIST = "btpower.ko bt_fm_slim.ko"


do_configure[noexec] = "1"

do_compile[depends] += "virtual/kernel:do_shared_workdir"
do_compile[cleandirs] += "${INTERMEDIATE_KERNEL_PATH}"

do_compile() {

    cd ${KERNEL_PLATFORM_PATH}
	
     # bt-kernel BUILD.bazel depends on //wlan/platform. Make the unpacked
     # WLAN Bazel package visible from the kernel-platform Bazel workspace.
     ln -sfn ${UNPACKDIR}/wlan ${KERNEL_PLATFORM_PATH}/wlan

    TARGET_BOARD_PLATFORM=${TARGET_BOARD_PLATFORM} \
    VARIANT=${KERNEL_DEFCONFIG_VARIANT} \
    ENABLE_DDK_BUILD=true \
    BUILD_CONFIG=${KERNEL_BUILD_CONFIG} \
    EXT_MODULES=${EXT_MODULES} \
    ROOTDIR=${WORKDIR}/ \
    KERNEL_KIT=${KERNEL_PREBUILT_PATH} \
    OUT_DIR=${INTERMEDIATE_KERNEL_PATH} \
    INPLACE_COMPILE=y \
    MODULE_OUT=${S} \
    ./build/build_module.sh
}

do_install[cleandirs] += "${S}/unstripped"
do_install() {
    install -d ${S}/unstripped
    install -m 0755 `find ${S} -name '*.ko'` -D ${S}/unstripped

    install -d ${D}${nonarch_base_libdir}/modules/${KERNEL_VERSION}

    STRIP_TOOL="${STAGING_DIR_NATIVE}/usr/bin/aarch64-oe-linux/aarch64-oe-linux-strip"
    if [ ! -x "$STRIP_TOOL" ]; then
      STRIP_TOOL="${STAGING_DIR_NATIVE}/usr/bin/aarch64-oe-linux/aarch64-oe-linux-strip"
      if [ ! -x "$STRIP_TOOL" ]; then
        STRIP_TOOL="cp"
      fi
    fi

    echo $STRIP_TOOL

    # strip debug symbols
    for module in ${MODULE_LIST}; do
      if [ "${STRIP_TOOL}" = "cp" ]; then
        cp ${S}/unstripped/${module} ${D}${nonarch_base_libdir}/modules/${KERNEL_VERSION}/${module}
      else
        ${STRIP_TOOL} --strip-debug ${S}/unstripped/${module} -o ${D}${nonarch_base_libdir}/modules/${KERNEL_VERSION}/${module}
      fi
    done
}

do_install:append:kalama() {
    install -d ${D}${sysconfdir}/initscripts
    install -d ${D}${systemd_unitdir}/system/multi-user.target.wants/
    install -m 755 ${UNPACKDIR}/bt_dlkm ${D}${sysconfdir}/initscripts
    install -m 0644 ${UNPACKDIR}/bt_dlkm.service -D ${D}${systemd_unitdir}/system/bt_dlkm.service
    cd ${D}${systemd_unitdir}/system/multi-user.target.wants/ && ln -s ../bt_dlkm.service bt_dlkm.service
}

do_install:append:qcm2290-mtp() {
    install -d ${D}${sysconfdir}/initscripts
    install -d ${D}${systemd_unitdir}/system/multi-user.target.wants/
    install -m 755 ${WORKDIR}/bt_dlkm ${D}${sysconfdir}/initscripts
    install -m 0644 ${WORKDIR}/bt_dlkm.service -D ${D}${systemd_unitdir}/system/bt_dlkm.service
    cd ${D}${systemd_unitdir}/system/multi-user.target.wants/ && ln -s ../bt_dlkm.service bt_dlkm.service
}

do_install:append:qcm4325-mtp() {
    install -d ${D}${sysconfdir}/initscripts
    install -d ${D}${systemd_unitdir}/system/multi-user.target.wants/
    install -m 755 ${WORKDIR}/bt_dlkm ${D}${sysconfdir}/initscripts
    install -m 0644 ${WORKDIR}/bt_dlkm.service -D ${D}${systemd_unitdir}/system/bt_dlkm.service
    cd ${D}${systemd_unitdir}/system/multi-user.target.wants/ && ln -s ../bt_dlkm.service bt_dlkm.service
}

do_deploy() {
    install -d ${DEPLOYDIR}/kernel_modules
    for module in ${MODULE_LIST}; do
        install -m 0755 ${S}/unstripped/${module} ${DEPLOYDIR}/kernel_modules/${module}
    done
}

addtask do_deploy after do_install

FILES:${PN} += "${sysconfdir}/*"
FILES:${PN} += "${systemd_unitdir}/*"
FILES:${PN} += "${nonarch_base_libdir}/modules/${KERNEL_VERSION}/*"
FILES:${PN} += "${base_libdir}/modules/*"

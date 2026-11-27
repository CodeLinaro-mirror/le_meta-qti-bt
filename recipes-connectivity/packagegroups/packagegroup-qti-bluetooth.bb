SUMMARY = "Package group to bring in BT releated packages for LE system"

LICENSE = "BSD-3-Clause"

PACKAGE_ARCH = "${TUNE_PKGARCH}"
inherit packagegroup

PROVIDES = "${PACKAGES}"

PACKAGES = "${PN}"

BTVENDOR ?= 'False'

BTVENDOR:qcm6490 = 'True'
BTVENDOR:kera = 'True'

RDEPENDS:${PN} = "\
    btdevicetree \
    ${@oe.utils.conditional('BTVENDOR', 'True', 'libbt-vendor', '', d)} \
    fluoride \
    bt-app \
    bt-dlkm-kernel \
    hidl-client \
    bthost-ipc \
    bt-cert \
"

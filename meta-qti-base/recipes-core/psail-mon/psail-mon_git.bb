SUMMARY = "PSAIL monitor control service"
DESCRIPTION = "Provides persistent PSAIL monitor control through PIL and AOP QMP"
HOMEPAGE = "https://git.codelinaro.org"
SECTION = "base"
LICENSE = "BSD-3-Clause-Clear"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/BSD-3-Clause-Clear;md5=7a434440b651f4a472ca93716d01033a"

DEPENDS += "virtual/kernel-headers libstd systemd libkiumd libpil-client"
DEPENDS += "${@bb.utils.contains('MACHINE_FEATURES', 'qti-umd', 'safelinux-cfg-modules', '', d)}"

SRC_URI = "${PATH_TO_REPO}/vendor/qcom/opensource/safelinux-services/psail_mon/.git;protocol=${PROTO};destsuffix=/vendor/qcom/opensource/safelinux-services/psail_mon;usehead=1"
SRCREV = "${AUTOREV}"
S = "${WORKDIR}/vendor/qcom/opensource/safelinux-services/psail_mon"

inherit systemd cmake pkgconfig

SYSTEMD_SERVICE:${PN} = "psail-mon.service"

FILES:${PN} += " \
    ${systemd_unitdir}/* \
    ${datadir}/doc/psail-mon/readme.txt \
"

CFLAGS += " \
    ${@bb.utils.contains('MACHINE_FEATURES', 'qti-umd', '-I${STAGING_INCDIR}/', '', d)} \
    ${@bb.utils.contains('MACHINE_FEATURES', 'qti-umd', '-I${STAGING_INCDIR}/uapi', '', d)} \
    -I${STAGING_INCDIR}/${PREFERRED_PROVIDER_virtual/kernel} \
"

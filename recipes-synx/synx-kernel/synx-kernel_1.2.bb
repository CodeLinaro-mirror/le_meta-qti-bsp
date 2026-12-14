inherit linux-kernel-base deploy

DESCRIPTION = "QTI synx kernel driver"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://${COREBASE}/meta/files/common-licenses/${LICENSE};md5=801f80980d171dd6425610833a22dbe6"
PR = "r0"

COMPATIBLE_MACHINE = "kalama"

DEPENDS += "virtual/kernel"

do_compile[depends] += "virtual/kernel:do_shared_workdir"

FILESPATH =+ "${WORKSPACE}:"
SRC_URI += "file://vendor/qcom/opensource/synx-kernel/"
SRC_URI += "file://${BASEMACHINE}/synx_load.conf"
SRC_URI += "file://synx.rules"

S = "${UNPACKDIR}/vendor/qcom/opensource/synx-kernel"
SYNX_OUTPUT_DIR = "${WORKDIR}/out/${KERNEL_DEFCONFIG}/synx-kernel"
EXT_MODULES = "${@os.path.relpath(d.getVar('S'), d.getVar('KERNEL_PLATFORM_PATH'))}"

KERNEL_VERSION = "${@get_kernelversion_file("${STAGING_KERNEL_BUILDDIR}")}"
SYNX_DDK_ARGS = "ENABLE_DDK_BUILD=true TARGET_BOARD_PLATFORM=${TARGET_BOARD_PLATFORM} VARIANT=${@('${KERNEL_VARIANT}').replace('_', '-')}"

do_configure[noexec] = "1"
do_compile[cleandirs] += "${WORKDIR}/out/${KERNEL_DEFCONFIG}"

do_compile() {
    cd ${KERNEL_PLATFORM_PATH}
    BUILD_CONFIG=soc-repo/${KERNEL_CONFIG} \
    EXT_MODULES=${EXT_MODULES} \
    KERNEL_KIT=${KERNEL_PREBUILT_PATH} \
    OUT_DIR=${WORKDIR}/out/${KERNEL_DEFCONFIG} \
    MODULE_OUT=${SYNX_OUTPUT_DIR} \
    INPLACE_COMPILE=y \
    KERNEL_UAPI_HEADERS_DIR=${STAGING_KERNEL_BUILDDIR} \
    ${SYNX_DDK_ARGS} \
    KBUILD_EXTRA_SYMBOLS=${STAGING_DIR_HOST}/lib/modules/${KERNEL_VERSION}/Module.symvers \
    ./build/build_module.sh

    # Verify synx-driver.ko was produced
    if [ -z "$(find ${SYNX_OUTPUT_DIR} -name 'synx-driver.ko' 2>/dev/null)" ]; then
        bbfatal "synx-driver.ko not found in ${SYNX_OUTPUT_DIR} after build"
    fi
}

do_install() {
    install -d ${D}${base_libdir}/modules/${KERNEL_VERSION}
    install -m 0644 ${UNPACKDIR}/${BASEMACHINE}/synx_load.conf \
        -D ${D}${sysconfdir}/modules-load.d/synx_load.conf
    install -m 0644 ${UNPACKDIR}/synx.rules \
        -D ${D}${sysconfdir}/udev/rules.d/synx.rules

    # .ko files land in subdirectories under SYNX_OUTPUT_DIR when built with DDK
    for koname in synx-driver qcom_ipc_lite; do
        kofile=$(find ${SYNX_OUTPUT_DIR} -name "${koname}.ko" 2>/dev/null | head -1)
        if [ -n "$kofile" ]; then
            install -m 0755 "$kofile" \
                -D ${D}${base_libdir}/modules/${KERNEL_VERSION}/${koname}.ko
        fi
    done

    # Install Module.symvers if present
    symvers=$(find ${SYNX_OUTPUT_DIR} -name "Module.symvers" 2>/dev/null | head -1)
    if [ -n "$symvers" ]; then
        install -m 0755 "$symvers" \
            -D ${D}${base_libdir}/modules/${KERNEL_VERSION}/synx-kernel/Module.symvers
    fi

    # Install kernel UAPI header to distinct path for userspace consumption
    install -Dm0644 ${S}/include/uapi/synx/media/synx.h \
        ${D}${includedir}/synx-kernel/media/synx.h
}

do_deploy() {
    install -d ${DEPLOYDIR}/kernel_modules
    for kmod in $(find ${D} -name "*.ko"); do
        install -m 0644 $kmod ${DEPLOYDIR}/kernel_modules
    done
}

addtask deploy after do_install before do_package

FILES:${PN} += "${base_libdir}/modules/*/*.ko"
FILES:${PN} += "${sysconfdir}/modules-load.d/synx_load.conf"
FILES:${PN} += "${sysconfdir}/udev/rules.d/synx.rules"
FILES:${PN}-dev += "${base_libdir}/modules/*/synx-kernel/Module.symvers"
FILES:${PN}-dev += "${includedir}/synx-kernel/media/synx.h"
do_rm_work[noexec] = "1"

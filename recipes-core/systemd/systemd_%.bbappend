#Add qti specific changes only when qt-disro is enabled.
QTI_SYSTEMD_INC = ""
QTI_SYSTEMD_INC:qti-distro-base = "${THISDIR}/qti-systemd.inc"
include ${QTI_SYSTEMD_INC}

SRC_URI:append = " file://platform.rules"

do_install:append() {
    sed -i '/group:wheel/d' ${D}${exec_prefix}/lib/tmpfiles.d/systemd.conf
    if ${@bb.utils.contains_any('MACHINE_FEATURES', 'qti-vm', 'true', 'false', d)}; then
        sed -i 's/#children_max=/children_max=2/' ${D}/etc/udev/udev.conf
    fi
    install -m 0644 ${WORKDIR}/platform.rules -D ${D}${sysconfdir}/udev/rules.d/platform.rules
}

do_install:append:qti-distro-camera() {
    # Prioritize camera heaps once, including when both overrides are present.
    case ":${MACHINEOVERRIDES}:" in
        *:sun:*|*:kera:*)
            sed -i 's/--prioritized-subsystem=module,/--prioritized-subsystem=dma_heap,module,/' \
                ${D}${systemd_system_unitdir}/systemd-udev-trigger.service
            ;;
    esac
}

do_install:append:mdm9607() {
   #  Mask journaling services by default.
   #  'systemctl unmask' can be used on device to enable them if needed.
   ln -sf /dev/null ${D}${systemd_unitdir}/system/systemd-journald.service
   ln -sf /dev/null ${D}${systemd_unitdir}/system/sysinit.target.wants/systemd-journal-flush.service
   ln -sf /dev/null ${D}${systemd_unitdir}/system/sysinit.target.wants/systemd-journal-catalog-update.service
}

do_install:append:qcs610-odk-64() {
   #  For QCS610-odk-64 Oneshot should be replace as simple
   #  Boot performance improvement for Talos SP 
    sed -i 's/^Type=oneshot$/Type=simple/' ${D}${systemd_unitdir}/system/systemd-modules-load.service
}

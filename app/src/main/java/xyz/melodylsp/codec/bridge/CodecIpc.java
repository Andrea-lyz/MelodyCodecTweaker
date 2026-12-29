package xyz.melodylsp.codec.bridge;

/**
 * Broadcast IPC constants for the A2DP codec bridge.
 *
 * <p>The ServiceManager/AIDL path is still preferred when a ROM allows
 * {@code com.android.bluetooth} to register a process-local service. Some ColorOS 16 builds block
 * that registration with SELinux while also enforcing CDM on Melody-side direct A2DP calls, so we
 * keep this targeted broadcast channel as the stable fallback.</p>
 */
public final class CodecIpc {

    public static final String MELODY_PKG = "com.oplus.melody";
    public static final String BLUETOOTH_PKG = "com.android.bluetooth";

    public static final String ACTION_QUERY_CODEC = "xyz.melodylsp.codec.action.QUERY_CODEC";
    public static final String ACTION_SET_CODEC = "xyz.melodylsp.codec.action.SET_CODEC";
    public static final String ACTION_SET_OPTIONAL_CODECS =
            "xyz.melodylsp.codec.action.SET_OPTIONAL_CODECS";
    public static final String ACTION_CODEC_STATE = "xyz.melodylsp.codec.action.CODEC_STATE";
    public static final String ACTION_QUERY_NATIVE_PATCH =
            "xyz.melodylsp.codec.action.QUERY_NATIVE_PATCH";
    public static final String ACTION_NATIVE_PATCH_STATE =
            "xyz.melodylsp.codec.action.NATIVE_PATCH_STATE";
    public static final String ACTION_GAME_MODE_STATE =
            "xyz.melodylsp.codec.action.GAME_MODE_STATE";
    /**
     * 模块 App 向单个作用域进程请求一次「当前状态」快照（只读）。见
     * {@code diag.StatusProbe}：探测请求只带 token 与随机 probe id，作用域以
     * {@link #ACTION_STATUS_REPORT} 定向回给模块 App 包。
     */
    public static final String ACTION_STATUS_PROBE =
            "xyz.melodylsp.codec.action.STATUS_PROBE";
    /** 作用域 → 模块 App 的状态快照回复，正文为 {@link #EXTRA_STATUS_REPORT} 里的 JSON。 */
    public static final String ACTION_STATUS_REPORT =
            "xyz.melodylsp.codec.action.STATUS_REPORT";
    public static final String ACTION_SET_LHDC_POLICY =
            "xyz.melodylsp.codec.action.SET_LHDC_POLICY";
    public static final String ACTION_LHDC_DIAGNOSTIC_LIVE_CONTROL =
            "xyz.melodylsp.codec.action.LHDC_DIAGNOSTIC_LIVE_CONTROL";
    public static final String ACTION_LHDC_DIAGNOSTIC_LIVE_SAMPLE =
            "xyz.melodylsp.codec.action.LHDC_DIAGNOSTIC_LIVE_SAMPLE";

    /** Module-wide SharedPreferences file shared by the UI and the bluetooth process. */
    public static final String PREFS_MODULE = "module_prefs";
    /** Experimental governor switch (default off); mirrored to the bluetooth process. */
    public static final String KEY_GOVERNOR_EXPERIMENTAL_ENABLED =
            "governor_experimental_enabled";
    /** Experimental: keep LHDC adaptive bitrate while headset spatial audio is on (default off). */
    public static final String KEY_SPATIAL_BITRATE_EXPERIMENTAL_ENABLED =
            "spatial_bitrate_experimental_enabled";

    public static final String EXTRA_TOKEN = "token";
    public static final String EXTRA_REQUEST_ID = "request_id";
    public static final String EXTRA_MAC = "mac";
    public static final String EXTRA_OK = "ok";
    public static final String EXTRA_RESULT = "result";

    public static final String EXTRA_CODEC_TYPE = "codec_type";
    public static final String EXTRA_SAMPLE_RATE = "sample_rate";
    public static final String EXTRA_BITS_PER_SAMPLE = "bits_per_sample";
    public static final String EXTRA_CHANNEL_MODE = "channel_mode";
    public static final String EXTRA_CODEC_SPECIFIC_1 = "codec_specific_1";
    public static final String EXTRA_CODEC_SPECIFIC_2 = "codec_specific_2";
    public static final String EXTRA_CODEC_SPECIFIC_3 = "codec_specific_3";
    public static final String EXTRA_CODEC_SPECIFIC_4 = "codec_specific_4";
    public static final String EXTRA_SELECTABLE_SPECIFIC_1 = "selectable_specific_1";
    public static final String EXTRA_SELECTABLE_SAMPLE_RATE_MASK = "selectable_sample_rate_mask";
    public static final String EXTRA_SELECTABLE_CODEC_TYPES = "selectable_codec_types";
    public static final String EXTRA_SELECTABLE_CODEC_SAMPLE_RATES =
            "selectable_codec_sample_rates";
    public static final String EXTRA_SELECTABLE_CODEC_BITS_PER_SAMPLE =
            "selectable_codec_bits_per_sample";
    public static final String EXTRA_SELECTABLE_CODEC_CHANNEL_MODES =
            "selectable_codec_channel_modes";
    public static final String EXTRA_SELECTABLE_CODEC_SPECIFIC_1_VALUES =
            "selectable_codec_specific_1_values";
    public static final String EXTRA_OPTIONAL_CODECS_SUPPORTED = "optional_codecs_supported";
    public static final String EXTRA_OPTIONAL_CODECS_ENABLED = "optional_codecs_enabled";
    public static final String EXTRA_OPTIONAL_CODECS_ENABLE = "optional_codecs_enable";
    public static final String EXTRA_READ_TIMESTAMP_MS = "read_timestamp_ms";
    public static final String EXTRA_NATIVE_PATCH_STATUS = "native_patch_status";
    public static final String EXTRA_NATIVE_PATCH_DETAIL = "native_patch_detail";
    public static final String EXTRA_NATIVE_PATCH_PATCHED = "native_patch_patched";
    public static final String EXTRA_NATIVE_PATCH_ORIGINAL = "native_patch_original";
    public static final String EXTRA_NATIVE_PATCH_SUCCESS = "native_patch_success";
    public static final String EXTRA_NATIVE_PATCH_FAST_SWITCH_STATUS =
            "native_patch_fast_switch_status";
    public static final String EXTRA_NATIVE_PATCH_FAST_SWITCH_DETAIL =
            "native_patch_fast_switch_detail";
    public static final String EXTRA_NATIVE_PATCH_FAST_SWITCH_PATCHED =
            "native_patch_fast_switch_patched";
    public static final String EXTRA_NATIVE_PATCH_FAST_SWITCH_ORIGINAL =
            "native_patch_fast_switch_original";
    public static final String EXTRA_NATIVE_PATCH_FAST_SWITCH_SUCCESS =
            "native_patch_fast_switch_success";
    public static final String EXTRA_LHDC_GOVERNOR_BITRATE_KBPS =
            "lhdc_governor_bitrate_kbps";
    public static final String EXTRA_GAME_MODE_ACTIVE = "game_mode_active";
    public static final String EXTRA_GAME_MODE_TYPE = "game_mode_type";
    public static final String EXTRA_GAME_MODE_SOURCE = "game_mode_source";
    public static final String EXTRA_GAME_MODE_TTL_MS = "game_mode_ttl_ms";
    public static final String EXTRA_LHDC_POLICY = "lhdc_policy";
    public static final String EXTRA_LHDC_POLICY_REASON = "lhdc_policy_reason";
    /** Optional peer max-bitrate ceiling in kbps (0 = not supplied), sent with the policy. */
    public static final String EXTRA_LHDC_POLICY_CEILING_KBPS = "lhdc_policy_ceiling_kbps";
    public static final String EXTRA_DIAGNOSTIC_LIVE_ENABLED = "diagnostic_live_enabled";
    public static final String EXTRA_DIAGNOSTIC_LIVE_PAYLOAD = "diagnostic_live_payload";
    /** Carried by {@link #ACTION_LHDC_DIAGNOSTIC_LIVE_CONTROL}: experimental governor state. */
    public static final String EXTRA_GOVERNOR_EXPERIMENTAL_ENABLED =
            "governor_experimental_enabled";
    /** Carried by {@link #ACTION_LHDC_DIAGNOSTIC_LIVE_CONTROL}: spatial-audio bitrate switch. */
    public static final String EXTRA_SPATIAL_BITRATE_EXPERIMENTAL_ENABLED =
            "spatial_bitrate_experimental_enabled";
    /** 随机探测标识（{@link #ACTION_STATUS_PROBE} / {@link #ACTION_STATUS_REPORT}）。 */
    public static final String EXTRA_PROBE_ID = "probe_id";
    /** 回复方作用域名：host / bluetooth / wirelesssettings。 */
    public static final String EXTRA_STATUS_SCOPE = "status_scope";
    /** 回复正文：作用域当前事实的 JSON（见 {@code diag.StatusProbe}）。 */
    public static final String EXTRA_STATUS_REPORT = "status_report";

    public static final String TOKEN = "mlcdc-codec-v1";

    private CodecIpc() {
    }
}

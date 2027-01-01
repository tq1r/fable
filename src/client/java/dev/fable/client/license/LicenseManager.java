package dev.fable.client.license;

/**
 * License stub. The old Aspirin client gated module enabling behind a
 * baked-in license; Fable has no licensing, so this always reports a
 * licensed/unknown state and never blocks anything. The enum + getters are
 * kept so ported UI code (license pill on the Profile page, enable gate in
 * {@code Module}) compiles and behaves exactly as the unknown-state path did.
 */
public final class LicenseManager {
	public enum LicenseState {
		VALID,
		ACTIVATION_REQUIRED,
		NO_LICENSE_BAKE,
		HWID_MISMATCH,
		TAMPERED,
		UNKNOWN
	}

	private static final LicenseManager INSTANCE = new LicenseManager();

	private LicenseManager() {
	}

	public static LicenseManager get() {
		return INSTANCE;
	}

	public void init() {
		// no-op
	}

	public void tick() {
		// no-op
	}

	public LicenseState getState() {
		return LicenseState.VALID;
	}

	public boolean isLicensed() {
		return true;
	}
}

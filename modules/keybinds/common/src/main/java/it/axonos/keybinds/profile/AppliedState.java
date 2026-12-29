package it.axonos.keybinds.profile;

 
public final class AppliedState {

    public String appliedVersion = "";
    public String profileName = "";
     
    public String sha256 = "";
     
    public String appliedAt = "";

    public AppliedState() {
    }

    public AppliedState(String appliedVersion, String profileName, String sha256, String appliedAt) {
        this.appliedVersion = appliedVersion;
        this.profileName = profileName;
        this.sha256 = sha256;
        this.appliedAt = appliedAt;
    }
}

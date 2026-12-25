package com.healthtracker.osgi.profile.shell;

import com.healthtracker.osgi.core.api.Roles;
import com.healthtracker.osgi.core.api.User;
import com.healthtracker.osgi.profile.api.ActivityLevel;
import com.healthtracker.osgi.profile.api.Biometrics;
import com.healthtracker.osgi.profile.api.Gender;
import com.healthtracker.osgi.profile.api.Measurement;
import com.healthtracker.osgi.profile.api.ProfileOverview;
import com.healthtracker.osgi.profile.api.ProfileService;
import com.healthtracker.osgi.profile.api.WeightProgress;
import org.osgi.util.tracker.ServiceTracker;

import java.time.LocalDate;
import java.util.List;

// Gogo commands for Module 1. Each public method is one command, e.g. "profile:history".
public class ProfileCommands {

    static final String[] FUNCTIONS = {"usage", "setbio", "bio", "measure", "history", "delmeasure",
            "overview", "member"};

    private final ServiceTracker<ProfileService, ProfileService> tracker;

    ProfileCommands(ServiceTracker<ProfileService, ProfileService> tracker) {
        this.tracker = tracker;
    }

    public String usage() {
        return String.join("\n",
            "Profile commands (log in first with ht:login)",
            "  profile:setbio <heightCm> <weightKg> <birthDate> <MALE|FEMALE> <activity>   save and calculate",
            "      activity: SEDENTARY, LIGHT, MODERATE, ACTIVE or VERY_ACTIVE. Dates look like 2002-03-14.",
            "  profile:bio                                               show BMI, BMR and TDEE",
            "  profile:measure <weightKg>                                save today's weight",
            "  profile:measure <date> <weightKg> [waistCm] [bodyFat%]    save a measurement (0 = not measured)",
            "  profile:history                                           show measurements and weight change",
            "  profile:delmeasure <date>                                 delete a measurement",
            "  profile:overview                                          member: my profile, coach: my members",
            "  profile:member <memberId>                                 open one member (their COACH or ADMIN)");
    }

    // ---------- UC1.3 ----------

    public String setbio(double heightCm, double weightKg, String birthDate, String gender, String activity) {
        return run(() -> "Profile saved\n" + text(service().saveMyBiometrics(heightCm, weightKg,
                LocalDate.parse(birthDate), Gender.valueOf(gender.toUpperCase()),
                ActivityLevel.valueOf(activity.toUpperCase()))));
    }

    public String bio() {
        return run(() -> service().getMyBiometrics().map(this::text).orElse("No profile yet. Use profile:setbio."));
    }

    // ---------- UC1.4 ----------

    public String measure(double weightKg) {
        return measure(LocalDate.now().toString(), weightKg, 0, 0);
    }

    public String measure(String date, double weightKg) {
        return measure(date, weightKg, 0, 0);
    }

    public String measure(String date, double weightKg, double waistCm) {
        return measure(date, weightKg, waistCm, 0);
    }

    public String measure(String date, double weightKg, double waistCm, double bodyFatPct) {
        return run(() -> {
            service().saveMeasurement(new Measurement(LocalDate.parse(date), weightKg,
                    waistCm == 0 ? null : waistCm, bodyFatPct == 0 ? null : bodyFatPct));
            return "Saved " + weightKg + " kg on " + date;
        });
    }

    public String history() {
        return run(() -> {
            List<Measurement> list = service().getMyMeasurements();
            if (list.isEmpty()) {
                return "No measurements yet";
            }
            StringBuilder out = new StringBuilder(String.format("%-12s %11s %11s %11s%n",
                    "Date", "Weight (kg)", "Waist (cm)", "Body fat %"));
            for (Measurement m : list) {
                out.append(String.format("%-12s %11s %11s %11s%n", m.measuredOn(), m.weightKg(),
                        orDash(m.waistCm()), orDash(m.bodyFatPct())));
            }
            return out + service().getMyProgress().map(this::text).orElse("");
        });
    }

    public String delmeasure(String date) {
        return run(() -> {
            service().deleteMeasurement(LocalDate.parse(date));
            return "Deleted the measurement of " + date;
        });
    }

    // ---------- UC1.5 ----------

    public String overview() {
        return run(() -> {
            ProfileOverview o = service().getMyOverview();
            User me = o.user();
            if (Roles.COACH.equals(me.getRole())) {
                StringBuilder out = new StringBuilder("Coach " + me.fullName() + ", members: " + o.members().size() + "\n");
                out.append(String.format("%-4s %-20s %6s %6s %8s %8s%n", "ID", "Member", "BMI", "TDEE", "Weight", "Change"));
                for (ProfileOverview m : o.members()) {
                    out.append(String.format("%-4d %-20s %6s %6s %8s %8s%n", m.user().getId(), m.user().fullName(),
                            m.biometrics() == null ? "-" : orDash(m.biometrics().bmi()),
                            m.biometrics() == null ? "-" : orDash(m.biometrics().tdee()),
                            m.progress() == null ? "-" : m.progress().latestWeightKg(),
                            m.progress() == null ? "-" : change(m.progress().changeSinceFirst())));
                }
                return out.toString();
            }
            return text(o);
        });
    }

    public String member(long memberId) {
        return run(() -> text(service().getMemberOverview(memberId)));
    }

    // ---------- helpers ----------

    private String text(ProfileOverview o) {
        User u = o.user();
        String out = u.fullName() + " (id " + u.getId() + ", " + u.getRole() + "), " + u.getEmail();
        if (!Roles.MEMBER.equals(u.getRole())) {
            return out;
        }
        return out + "\nCoach: " + (u.getCoachId() == null ? "none yet" : "user " + u.getCoachId())
                + "\n" + (o.biometrics() == null ? "No biometric profile yet" : text(o.biometrics()))
                + "\n" + (o.progress() == null ? "No measurements yet" : text(o.progress()));
    }

    private String text(Biometrics b) {
        String body = b.age() + " years old, " + b.heightCm() + " cm, " + b.gender() + ", " + b.activityLevel();
        if (b.weightKg() == null) {
            return body + "\nAdd a weight with profile:measure to see BMI, BMR and TDEE";
        }
        return body + ", " + b.weightKg() + " kg"
                + "\nBMI  " + b.bmi() + " (" + b.bmiCategory() + ")"
                + "\nBMR  " + b.bmr() + " kcal per day"
                + "\nTDEE " + b.tdee() + " kcal per day";
    }

    private String text(WeightProgress p) {
        return "Now " + p.latestWeightKg() + " kg: " + change(p.changeSinceFirst()) + " since " + p.firstDate()
                + ", " + change(p.changeSincePrevious()) + " since the entry before";
    }

    private String change(double kg) {
        return (kg > 0 ? "+" : "") + kg + " kg";
    }

    private String orDash(Object value) {
        return value == null ? "-" : value.toString();
    }

    private ProfileService service() {
        ProfileService s = tracker.getService();
        if (s == null) {
            throw new IllegalStateException("ProfileService is not available. Is profile-impl started?");
        }
        return s;
    }

    private interface Action {
        String call();
    }

    // Shows a short error instead of a long stack trace
    private String run(Action action) {
        try {
            return action.call();
        } catch (RuntimeException e) {
            return "Error: " + e.getMessage();
        }
    }
}

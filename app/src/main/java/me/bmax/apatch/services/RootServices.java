package me.bmax.apatch.services;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.os.UserHandle;
import android.os.UserManager;
import android.util.Log;

import androidx.annotation.NonNull;

import com.topjohnwu.superuser.ipc.RootService;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import me.bmax.apatch.IAPRootService;
import rikka.parcelablelist.ParcelableListSlice;

public class RootServices extends RootService {
    private static final String TAG = "RootServices";

    @Override
    public IBinder onBind(@NonNull Intent intent) {
        return new Stub();
    }

    private static Set<Integer> getUserIds(UserManager um) {
        Set<Integer> result = new TreeSet<>();
        for (UserHandle profile : um.getUserProfiles()) {
            result.add(profile.hashCode());
        }
        try {
            Method getUsers = UserManager.class.getMethod("getUsers", boolean.class);
            for (Object user : (List<?>) getUsers.invoke(um, true)) {
                Class<?> type = user.getClass();
                if ((boolean) type.getMethod("isEnabled").invoke(user)
                        && (boolean) type.getMethod("supportsSwitchTo").invoke(user)
                        && !(boolean) type.getMethod("isRestricted").invoke(user)) {
                    result.add(type.getField("id").getInt(user));
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w(TAG, "Cannot enumerate additional users", e);
        }
        return result;
    }

    ArrayList<PackageInfo> getInstalledPackagesAll(int flags) {
        ArrayList<PackageInfo> packages = new ArrayList<>();
        for (int userId : getUserIds(getSystemService(UserManager.class))) {
            Log.i(TAG, "getInstalledPackagesAll: " + userId);
            packages.addAll(getInstalledPackagesAsUser(flags, userId));
        }
        return packages;
    }

    List<PackageInfo> getInstalledPackagesAsUser(int flags, int userId) {
        try {
            PackageManager pm = getPackageManager();
            Method getInstalledPackagesAsUser = pm.getClass().getMethod("getInstalledPackagesAsUser", int.class, int.class);
            return (List<PackageInfo>) getInstalledPackagesAsUser.invoke(pm, flags, userId);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.e(TAG, "Cannot list packages for user " + userId, e);
        }

        return new ArrayList<>();
    }

    class Stub extends IAPRootService.Stub {
        @Override
        public ParcelableListSlice<PackageInfo> getPackages(int flags) {
            List<PackageInfo> list = getInstalledPackagesAll(flags);
            Log.i(TAG, "getPackages: " + list.size());
            return new ParcelableListSlice<>(list);
        }

    }
}
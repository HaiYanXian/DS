package com.wdsdgjx1.ds.feature.home

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * 图片/相册权限是否已授予。
 * Android 14 的「仅允许部分照片」（READ_MEDIA_VISUAL_USER_SELECTED）也算已授予，
 * 设置页与自定义页用同一个实现，避免部分授权用户被反复要求授权。
 */
fun imagePermissionGranted(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= 34 &&
        context.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
    ) return true
    val perm = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return context.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED
}

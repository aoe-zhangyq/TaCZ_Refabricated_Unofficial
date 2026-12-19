// HandTest 4: first-person LabPBR metals. Iron stays subdued on dark finishes.
#if defined OVERWORLD && defined ADVANCED_MATERIALS && defined REFLECTION_SPECULAR && MATERIAL_FORMAT == 1
{
    vec3 hvRay = reflect(normalize(viewPos), normalize(newNormal));
    float hvDist = dot(hvRay, normalize(vec3(1.0, 0.22, 0.36))) + 0.06;
    // Evaluate derivatives before the material branch. Bound the footprint at silhouettes.
    float hvPixel = min(length(vec2(dFdx(hvDist), dFdy(hvDist))), 0.24);
    float skyDot = dot(hvRay, upVec);
    float sideDist = dot(hvRay, normalize(vec3(0.94, -0.17, -0.29))) - 0.30 + 0.09 * skyDot;
    float sidePixel = min(length(vec2(dFdx(sideDist), dFdy(sideDist))), 0.28);
    float hvCode = f0 * 255.0;
    // Discrete IDs, stored in green. Do not interpret nonmetal F0 as iron.
    float alloy = floor(hvCode + 0.5);
    bool iron = alloy == 230.0;
    bool chrome = alloy == 233.0;
    bool copper = alloy == 234.0;
    bool silver = alloy == 237.0;
    bool supported = (alloy >= 230.0 && alloy <= 234.0) || silver;
    float onset = iron ? 0.52 : (copper ? 0.42 : 0.48);
    if (supported && metalness > 0.5 && smoothness > onset) {
        float silverMix = (copper || alloy == 231.0) ? 0.0 : 1.0;
        float strength = iron ? 0.16 : (silver ? 1.06 : 1.0);
        float widthScale = chrome ? 0.77 : (iron ? 1.55 : 1.0);
        float polish = smoothstep(0.48, 0.90, smoothness);
        float coreWidth = mix(0.071, 0.117, silverMix) * widthScale * (1.20 - 0.4 * polish);
        float filteredWidth = sqrt(coreWidth * coreWidth + 0.11552 * hvPixel * hvPixel);
        float coreCoord = hvDist / filteredWidth;
        float core = exp2(-coreCoord * coreCoord) * coreWidth / filteredWidth;
        float wingCoord = (hvDist + 0.042) / mix(0.235, 0.32, silverMix);
        float wing = exp2(-wingCoord * wingCoord);
        float facingWeight = smoothstep(-0.68, 0.44, hvRay.z);
        float weight = strength * smoothstep(onset, iron ? 0.74 : 0.65, smoothness) * facingWeight;
        float incident = max(albedo.r, max(albedo.g, albedo.b));
        vec3 bodyTint = mix(vec3(1.0, 0.62, 0.17), vec3(0.91, 0.96, 1.0), silverMix);
        vec3 coreTint = mix(vec3(1.0, 0.85, 0.52), vec3(0.97, 0.985, 1.0), silverMix);
        if (copper) {
            // Keep brass-coloured ammunition warm without tinting all copper gold.
            bodyTint = vec3(1.0, 0.56, 0.18);
            coreTint = vec3(1.0, 0.81, 0.51);
        } else if (chrome) {
            bodyTint = vec3(0.91, 0.95, 1.0);
            coreTint = vec3(0.99, 0.995, 1.0);
        }
        // Let the return light move across the curved surface as the hand turns.
        float sideWidth = mix(0.103, 0.158, silverMix);
        float sideAA = sqrt(sideWidth * sideWidth + 0.11552 * sidePixel * sidePixel);
        float sideCoord = sideDist / sideAA;
        float rim = exp2(-sideCoord * sideCoord) * sideWidth / sideAA;
        float skyAccess = smoothstep(0.08, 0.94, lightmap.y);
        float skyFacing = smoothstep(-0.38, 0.79, skyDot);
        float skyFill = skyFacing * (0.24 + 0.52 * skyAccess);
        float shade = (1.0 - skyAccess) * (1.0 - smoothstep(0.018, 0.13, incident));
        // Localised glint on curved tips. Keep it broad enough for small projected radii.
        float tipCoord = (hvRay.y - 0.40) * 3.2;
        float tip = exp2(-tipCoord * tipCoord) * core;
        vec3 lobe = coreTint * (mix(5.85, 2.75, silverMix) * core)
                  + bodyTint * (mix(1.26, 1.18, silverMix) * wing);
        lobe += coreTint * (mix(2.4, 0.48, silverMix) * tip + mix(1.42, 0.96, silverMix) * rim);
        lobe += bodyTint * (skyFill + shade * 0.32);
        float response = incident * (1.0 + shade * mix(0.36, 0.23, silverMix)) / (1.0 + 12.0 * incident);
        // Compensate for the darker diffuse term of highly polished chrome.
        if (chrome) response *= 1.30 + 0.18 * shade;
        albedo.rgb += weight * response * lobe;
    }
}
#endif

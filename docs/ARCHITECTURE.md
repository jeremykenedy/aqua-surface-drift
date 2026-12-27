# Architecture

The app uses a GLSurfaceView inside a FrameLayout for both full screen preview and DreamService playback. A transparent native view draws the optional clock above the GL surface.

The local water shader derives surface normals from crossing waves. Those normals distort the reflected sky and refracted bottom. Light absorption changes with depth. Moving caustics illuminate the seabed and pool tiles. The shader renders continuously from elapsed time and uses no recorded video.

Settings remain in the existing private preference store. The exported settings provider validates updates and exposes the available controls. Preview and DreamService share the same renderer. Rendering requests stop when the activity pauses or the dream stops.

Balanced and Smooth render at up to 720p. Detail renders at up to 1080p. The display aspect ratio is preserved. Actual performance depends on the TV GPU and selected effects.

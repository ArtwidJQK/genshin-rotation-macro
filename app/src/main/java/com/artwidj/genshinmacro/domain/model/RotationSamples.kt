package com.artwidj.genshinmacro.domain.model

/** Explicitly imported sample supplied by the user. Never replaces an existing rotation. */
object RotationSamples {
    private fun tap(id: String, x: Double, y: Double, delay: Long) =
        RotationAction.Tap(id, NormalizedPoint(x.toFloat(), y.toFloat()), delay, 500L)
    private fun hold(id: String, x: Double, y: Double, duration: Long, delay: Long) =
        RotationAction.Hold(id, NormalizedPoint(x.toFloat(), y.toFloat()), duration, delay)
    private fun step(n: Int, id: String, group: String, vararg actions: RotationAction) =
        RotationStep(id, "Bước $n", listOf(ActionGroup(group, ExecutionMode.SEQUENTIAL, actions.toList())))

    fun mavuika() = Rotation(
        id = "a86d3433-1e6d-4d81-a981-bd0c4ed46bb0",
        name = "Mavuika",
        orientation = ScreenOrientation.LANDSCAPE,
        updatedAtEpochMs = 1798321389798,
        loop = LoopSettings(LoopMode.FIXED, 1, 0),
        steps = listOf(
            step(1, "ebec28bb-8dd5-4a10-8f3e-a9a9acd4efbc", "5bfd1b7a-7040-442d-854f-f6d42fdb86cc",
                tap("3553adcb-aa33-497f-a1c9-6e853a895fd2", 0.7301430106163025, 0.8657939434051514, 300)),
            step(2, "c6e129c4-dbf2-40b7-8a5c-4de52fd3c26d", "ae23425d-b6b6-4c15-9190-959dfe7069aa",
                tap("0e05f9f8-4f94-4118-a512-22b66307966c", 0.8949999809265137, 0.22484111785888672, 350)),
            step(3, "a1a17709-5742-4050-a66b-9ee7aac31b67", "2239ee24-b992-49d4-9466-e539ef2b1934",
                tap("85ed3616-01ac-43c5-af85-738e13e5928d", 0.6577500700950623, 0.8976190686225891, 500)),
            step(4, "67605533-a4e2-48a2-a21e-5597aea4578c", "dbec0743-1af8-4a3c-a624-73aeae7cd791",
                tap("57a9d7c3-7660-4256-85db-171af53068a6", 0.9008213877677917, 0.3188096880912781, 450)),
            step(5, "45e349d6-0677-445a-a354-77ff984d7cbe", "243617a2-f404-42c8-8e18-c4d06e4be9b9",
                tap("11b2f6da-825e-4b4f-9b9e-a157aac3b0cf", 0.7255001664161682, 0.8632541298866272, 400)),
            step(6, "5da13279-43e5-4b9d-8848-8726ab07811d", "bd7e21db-d2aa-4304-9735-3b0efd0e48db",
                tap("2eeffd2f-98a8-49f3-8717-e83e63dd5a5a", 0.8001070618629456, 0.7530156970024109, 350),
                tap("0987596d-3cd8-4c38-a038-c152765cf136", 0.8001070618629456, 0.7530156970024109, 500)),
            step(7, "ead3438a-0984-466e-b89a-3912788c850e", "d37682f7-9a86-4a96-a0b0-f1da1496d107",
                tap("f36884d9-9e0e-4872-9940-b08f0caafa32", 0.8911784887313843, 0.44055524468421936, 350)),
            step(8, "a39c6be3-9850-48a8-8e77-0788830dfcc8", "5c207137-ecf0-4c3a-922c-8ea4c7583b52",
                tap("76f0e118-1c06-493b-9c57-a27ef9098e06", 0.7254642248153687, 0.8514283895492554, 750)),
            step(9, "cb8197a2-f36e-46e2-a63f-8ca11668fe13", "3498da7d-7938-4923-8ec3-48a62717fbfa",
                tap("5cb83a50-fd23-4e9a-a277-b2a6e025d2e0", 0.6537855863571167, 0.894444465637207, 2000)),
            step(10, "789ce409-4d4a-47f2-af0e-61116dcd2c6e", "d8ec19a4-4406-402d-97a8-b13061c27216",
                tap("bf86e56c-81f5-4ec6-9d97-43ddef284e70", 0.9027144908905029, 0.20928587019443512, 400)),
            step(11, "c2d82a7e-3371-4c80-985c-1907bef3b7c7", "e66848b9-5008-4d75-8010-b8b505f6a8d6",
                tap("cf56cabe-dfcf-40a0-95d9-e0a27fe58320", 0.6539285778999329, 0.9012695550918579, 800)),
            step(12, "b297eb21-3610-480f-b8e3-1a354fa506d5", "31c42374-02aa-4741-877c-94efb3fad8f7",
                hold("2de443a7-96f3-49f7-b953-14a1708ee980", 0.8071072697639465, 0.7677780985832214, 550, 300)),
            step(13, "8d0f481f-0c31-49e5-b38e-90837a971886", "addf5803-3b8f-46f9-aa4f-9be6ca53e35a",
                hold("863aaf1e-0d56-438d-b28d-109cff737456", 0.8060358762741089, 0.7744442820549011, 450, 300)),
            step(14, "84950737-6b74-4a3c-a872-f1f57e0adb13", "c9f138ec-734f-4cc4-8c1e-b1f0f3952686",
                tap("f7f7e4b6-d8fa-4152-85aa-495c249aff4c", 0.8762500286102295, 0.8592060208320618, 300)),
            step(15, "44e1d6bf-d469-4932-accb-a043cc456e0c", "ea32e71b-95f2-42d1-b268-1262e9db1b4c",
                hold("c4c154de-7a5c-466b-8d52-af2e983d67eb", 0.8120002150535583, 0.7617458701133728, 450, 300)),
            step(16, "52d55cb8-4554-410b-adb9-b620d2fe681c", "1a228df8-1ce0-4928-be10-241c184e4442",
                tap("4911a938-25c2-43f6-a40a-aa4153e25a11", 0.8746428489685059, 0.8557144403457642, 300)),
        )
    )
}

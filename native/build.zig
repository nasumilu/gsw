const std = @import("std");

const TargetSpec = struct {
    query: std.Target.Query,
    sub_dir: []const u8,
};

const release_targets = [_]TargetSpec{
    .{ .query = .{ .cpu_arch = .x86_64, .os_tag = .linux, .abi = .gnu }, .sub_dir = "linux-x86_64" },
    .{ .query = .{ .cpu_arch = .aarch64, .os_tag = .linux, .abi = .gnu }, .sub_dir = "linux-aarch64" },
    .{ .query = .{ .cpu_arch = .x86_64, .os_tag = .windows, .abi = .gnu }, .sub_dir = "windows-x86_64" },
    .{ .query = .{ .cpu_arch = .aarch64, .os_tag = .windows, .abi = .gnu }, .sub_dir = "windows-aarch64" },
    .{ .query = .{ .cpu_arch = .x86_64, .os_tag = .macos }, .sub_dir = "macos-x86_64" },
    .{ .query = .{ .cpu_arch = .aarch64, .os_tag = .macos }, .sub_dir = "macos-aarch64" },
};

pub fn build(b: *std.Build) void {
    const optimize = b.standardOptimizeOption(.{
        .preferred_optimize_mode = .ReleaseFast,
    });

    const c_flags = [_][]const u8{
        "-std=c99",
        "-Wall",
        "-Wextra",
    };

    const gsw_root = b.path("gsw-c");

    // 1. Cross-compile shared libraries for all supported platforms into <prefix>/<os>-<arch>/
    for (release_targets) |spec| {
        const resolved_target = b.resolveTargetQuery(spec.query);

        const lib_mod = b.createModule(.{
            .target = resolved_target,
            .optimize = optimize,
            .link_libc = true,
        });
        lib_mod.addIncludePath(gsw_root);
        lib_mod.addCSourceFiles(.{
            .root = gsw_root,
            .files = &.{
                "gsw_oceanographic_toolbox.c",
                "gsw_saar.c",
            },
            .flags = &c_flags,
        });

        const lib = b.addLibrary(.{
            .name = "gswteos-10",
            .linkage = .dynamic,
            .root_module = lib_mod,
        });

        // Install directly to <prefix>/<os>-<arch>/ (e.g. target/native-out/linux-x86_64/libgswteos-10.so)
        const install_lib = b.addInstallArtifact(lib, .{
            .dest_dir = .{ .override = .{ .custom = spec.sub_dir } },
            // Omit Windows .pdb debug symbol files from the JAR resource output
            .pdb_dir = .disabled,
            // Omit Windows .lib import libraries since Java FFM loads the .dll dynamically
            .implib_dir = .disabled,
        });
        b.getInstallStep().dependOn(&install_lib.step);
    }

    // 2. Host-native verification executable (`zig build test`)
    const host_target = b.standardTargetOptions(.{});

    const host_lib_mod = b.createModule(.{
        .target = host_target,
        .optimize = optimize,
        .link_libc = true,
    });
    host_lib_mod.addIncludePath(gsw_root);
    host_lib_mod.addCSourceFiles(.{
        .root = gsw_root,
        .files = &.{
            "gsw_oceanographic_toolbox.c",
            "gsw_saar.c",
        },
        .flags = &c_flags,
    });

    const host_lib = b.addLibrary(.{
        .name = "gswteos-10",
        .linkage = .dynamic,
        .root_module = host_lib_mod,
    });

    const check_mod = b.createModule(.{
        .target = host_target,
        .optimize = optimize,
        .link_libc = true,
    });
    check_mod.addIncludePath(gsw_root);
    check_mod.addCSourceFiles(.{
        .root = gsw_root,
        .files = &.{"gsw_check_functions.c"},
        .flags = &c_flags,
    });
    check_mod.linkLibrary(host_lib);

    const check_exe = b.addExecutable(.{
        .name = "gsw_check",
        .root_module = check_mod,
    });

    const run_check = b.addRunArtifact(check_exe);
    const test_step = b.step("test", "Run the GSW-C verification suite on the host OS");
    test_step.dependOn(&run_check.step);
}

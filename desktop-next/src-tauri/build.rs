fn main() {
    let meta = include_str!("payload/release.txt");
    for (key, value) in ["NEXT_CODE", "NEXT_VERSION", "NEXT_HASH"]
        .iter()
        .zip(meta.lines())
    {
        println!("cargo:rustc-env={key}={value}");
    }
    println!("cargo:rerun-if-changed=../dist");
    tauri_build::build();
}

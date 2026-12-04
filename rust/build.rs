// filepath: rust/build.rs
fn main() {
    println!("cargo:rerun-if-changed=src/lib.rs");
}

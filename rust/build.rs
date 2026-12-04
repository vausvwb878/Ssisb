// filepath: rust/build.rs
fn main() {
    uniffi_build::generate_scaffolding("src/onemusic.udl").expect("Failed to generate UniFFI scaffolding");
}

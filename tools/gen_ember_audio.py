"""Emberwing. A tight plasma transient, a low thump and a short breech return."""
from gen_rail_audio import OUT, pulse, noise, write_clip

if __name__ == '__main__':
    shot = (.51*noise(1450,6900,.006) + .82*pulse(920,157,.005,.024)
            + .47*pulse(249,97,.012,.038,.002) + .31*noise(280,1650,.019,.002)
            + .19*pulse(1940,520,.009,.016,.004)
            + .12*noise(850,3600,.006,.041) + .08*pulse(720,427,.008,.021,.044))
    write_clip(OUT/'starlight-ember-pulse.ogg',shot,.145,.86)

import React from "react";
import {Composition} from "remotion";
import {PhoneXrayAd} from "./PhoneXrayAd";

export const RemotionRoot: React.FC = () => (
  <Composition
    id="PhoneXrayAd"
    component={PhoneXrayAd}
    durationInFrames={26 * 30}
    fps={30}
    width={1080}
    height={1920}
    defaultProps={{}}
  />
);

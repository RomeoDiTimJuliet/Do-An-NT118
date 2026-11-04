const assetPathPrefix = "https://www.figma.com/api/mcp/asset/3bdc12f1-5750-4553-8cec-80c5818eb7d0";
const imgBox = `${assetPathPrefix}/21b07.svg`;
const imgIconHome = `${assetPathPrefix}/face2.svg`;
const imgStar1 = `${assetPathPrefix}/c1a89.svg`;
const imgLine1 = `${assetPathPrefix}/c7f45.svg`;
const imgChecklistClipboard = `${assetPathPrefix}/34ea8.svg`;
const imgIconChevronRight = `${assetPathPrefix}/f5153.svg`;
const imgIconGroupLucideUsers = `${assetPathPrefix}/eab5b.svg`;

type ComponentFlashcardCpThiGianMiCuProps = {
  className?: string;
  selected?: "First" | "Second" | "None";
};

function ComponentFlashcardCpThiGianMiCu({ className, selected = "First" }: ComponentFlashcardCpThiGianMiCuProps) {
  const isNone = selected === "None";
  const isSecond = selected === "Second";
  return (
    <div className={className || "bg-[rgba(255,255,255,0)] h-[72px] relative w-[180px]"} id={isNone ? "node-422_3394" : isSecond ? "node-422_3386" : "node-422_3378"}>
      <button className="absolute bg-[rgba(255,255,255,0)] block h-[36px] left-0 overflow-clip top-0 w-[180px]" id={isNone ? "node-422_3395" : isSecond ? "node-422_3387" : "node-422_3379"} data-name="Row 1">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[14px] text-[#262626] text-[14px] text-left top-[10px] whitespace-nowrap" id={isNone ? "node-422_3396" : isSecond ? "node-422_3388" : "node-422_3380"} style={{ fontVariationSettings: '"wdth" 100' }}>{`mới nhất->cũ nhất`}</p>
        <div className={`absolute left-[150px] size-[16px] top-[10px] ${["Second", "None"].includes(selected) ? "bg-white border border-[#ccd1d9] border-solid rounded-[4px]" : ""}`} id={isNone ? "node-422_3397" : isSecond ? "node-422_3389" : "node-422_3381"} data-name="Box">
          {selected === "First" && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBox} />}
        </div>
      </button>
      <button className="absolute bg-[rgba(255,255,255,0)] block h-[36px] left-0 overflow-clip top-[36px] w-[180px]" id={isNone ? "node-422_3398" : isSecond ? "node-422_3390" : "node-422_3383"} data-name="Row 2">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[14px] text-[#262626] text-[14px] text-left top-[10px] whitespace-nowrap" id={isNone ? "node-422_3399" : isSecond ? "node-422_3391" : "node-422_3384"} style={{ fontVariationSettings: '"wdth" 100' }}>{`cũ nhất->mới nhất`}</p>
        <div className={`absolute left-[150px] size-[16px] top-[10px] ${isSecond ? "" : "bg-white border border-[#ccd1d9] border-solid rounded-[4px]"}`} id={isNone ? "node-422_3400" : isSecond ? "node-422_3392" : "node-422_3385"} data-name="Box">
          {isSecond && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBox} />}
        </div>
      </button>
    </div>
  );
}

type ComponentFlashcardCpTenAZZAProps = {
  className?: string;
  selected?: "First" | "Second" | "None";
};

function ComponentFlashcardCpTenAZZA({ className, selected = "First" }: ComponentFlashcardCpTenAZZAProps) {
  const isNone = selected === "None";
  const isSecond = selected === "Second";
  return (
    <div className={className || "bg-[rgba(255,255,255,0)] h-[72px] relative w-[180px]"} id={isNone ? "node-422_3370" : isSecond ? "node-422_3362" : "node-422_3354"}>
      <button className="absolute bg-[rgba(255,255,255,0)] block h-[36px] left-0 overflow-clip top-0 w-[180px]" id={isNone ? "node-422_3371" : isSecond ? "node-422_3363" : "node-422_3355"} data-name="Row 1">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[14px] text-[#262626] text-[14px] text-left top-[10px] whitespace-nowrap" id={isNone ? "node-422_3372" : isSecond ? "node-422_3364" : "node-422_3356"} style={{ fontVariationSettings: '"wdth" 100' }}>{`A->Z`}</p>
        <div className={`absolute left-[150px] size-[16px] top-[10px] ${["Second", "None"].includes(selected) ? "bg-white border border-[#ccd1d9] border-solid rounded-[4px]" : ""}`} id={isNone ? "node-422_3373" : isSecond ? "node-422_3365" : "node-422_3357"} data-name="Box">
          {selected === "First" && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBox} />}
        </div>
      </button>
      <button className="absolute bg-[rgba(255,255,255,0)] block h-[36px] left-0 overflow-clip top-[36px] w-[180px]" id={isNone ? "node-422_3374" : isSecond ? "node-422_3366" : "node-422_3359"} data-name="Row 2">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[14px] text-[#262626] text-[14px] text-left top-[10px] whitespace-nowrap" id={isNone ? "node-422_3375" : isSecond ? "node-422_3367" : "node-422_3360"} style={{ fontVariationSettings: '"wdth" 100' }}>{`Z->A`}</p>
        <div className={`absolute left-[150px] size-[16px] top-[10px] ${isSecond ? "" : "bg-white border border-[#ccd1d9] border-solid rounded-[4px]"}`} id={isNone ? "node-422_3376" : isSecond ? "node-422_3368" : "node-422_3361"} data-name="Box">
          {isSecond && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBox} />}
        </div>
      </button>
    </div>
  );
}

export default function Screen306SpXpBTh() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:2890" data-name="SCREEN 3 | 06 • Sắp xếp bộ thẻ">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:2891" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <div className="absolute bg-[#edebff] left-[330px] rounded-[20px] size-[40px] top-[49px]" data-node-id="422:2892" data-name="Avatar / open profile" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[350px] text-[#6158ef] text-[14px] text-center top-[60px] w-[38px]" data-node-id="422:2893" style={{ fontVariationSettings: '"wdth" 100' }}>
        ĐN
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[22px] top-[54px] w-[292px]" data-node-id="422:2894" style={{ fontVariationSettings: '"wdth" 100' }}>
        Thư viện flashcard
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[342px]" data-node-id="422:2895" style={{ fontVariationSettings: '"wdth" 100' }}>
        Bộ thẻ và thư mục
      </p>
      <div className="absolute bg-white h-[74px] left-0 top-[778px] w-[393px]" data-node-id="422:2896" data-name="BOTTOM NAV • 4 mục" />
      <div className="absolute bg-[#e5eaf3] h-px left-0 top-[778px] w-[393px]" data-node-id="422:2897" data-name="Rectangle" />
      <div className="absolute left-[37px] size-[24px] top-[789.5px]" data-node-id="422:2898" data-name="Icon / home">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconHome} />
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[49px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:2900" style={{ fontVariationSettings: '"wdth" 100' }}>
        Trang chủ
      </p>
      <div className="absolute bg-[#edebff] h-[30px] left-[115px] rounded-[14px] top-[786.5px] w-[64px]" data-node-id="422:2901" data-name="Selected" />
      <div className="absolute left-[135px] overflow-clip size-[24px] top-[789.5px]" data-node-id="422:2902" data-name="Icon / library">
        <div className="absolute contents left-[1.53px] top-0" data-node-id="422:2903" data-name="Flashcard / Custom icon">
          <div className="absolute border-[0.462px] border-black border-solid h-[20.308px] left-[1.53px] pointer-events-none rounded-[1.846px] top-[3.69px] w-[12.923px]" data-node-id="422:2904">
            <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.846px]" />
            <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.846px_0.277px_rgba(0,0,0,0.2)]" />
          </div>
          <div className="absolute border-[0.462px] border-black border-solid h-[20.308px] left-[1.53px] pointer-events-none rounded-[1.846px] top-[3.69px] w-[12.923px]" data-node-id="422:2905">
            <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.846px]" />
            <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.846px_1.846px_rgba(0,0,0,0.2)]" />
          </div>
          <div className="absolute flex h-[22.243px] items-center justify-center left-[2.64px] top-[0.88px] w-[16.253px]" data-node-id="422:2906">
            <div className="flex-none rotate-10">
              <div className="border-[0.462px] border-black border-solid h-[20.308px] pointer-events-none relative rounded-[1.846px] w-[12.923px]">
                <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.846px]" />
                <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.846px_0.277px_rgba(0,0,0,0.2)]" />
              </div>
            </div>
          </div>
          <div className="absolute flex h-[23.503px] items-center justify-center left-[3.38px] top-0 w-[19.089px]" data-node-id="422:2907">
            <div className="flex-none rotate-20">
              <div className="bg-[#d9d9d9] border-[0.462px] border-black border-solid h-[20.308px] relative rounded-[1.846px] w-[12.923px]" />
            </div>
          </div>
          <div className="absolute flex items-center justify-center left-[8.92px] size-[9.465px] top-[4.62px]" data-node-id="422:2908">
            <div className="flex-none rotate-20">
              <div className="relative size-[7.385px]">
                <div className="absolute inset-[0_2.45%_9.55%_2.45%]">
                  <img alt="" className="block max-w-none size-full" src={imgStar1} />
                </div>
              </div>
            </div>
          </div>
          <div className="absolute flex h-[4.473px] items-center justify-center left-[6.15px] top-[12px] w-[11.631px]" data-node-id="422:2909">
            <div className="flex-none rotate-[21.04deg]">
              <div className="h-0 relative w-[12.462px]">
                <div className="absolute inset-[-0.18px_0_0_0]">
                  <img alt="" className="block max-w-none size-full" src={imgLine1} />
                </div>
              </div>
            </div>
          </div>
          <div className="absolute flex h-[6.964px] items-center justify-center left-[4.98px] top-[13.88px] w-[9.836px]" data-node-id="422:2910">
            <div className="flex-none rotate-[21.04deg]">
              <p className="[word-break:break-word] font-['Inter:Regular'] font-normal leading-[normal] not-italic relative text-[#141414] text-[3.231px] whitespace-nowrap">Abc...</p>
            </div>
          </div>
        </div>
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[147px] text-[#6158ef] text-[10px] text-center top-[824px] w-[86px]" data-node-id="422:2911" style={{ fontVariationSettings: '"wdth" 100' }}>
        Flashcard
      </p>
      <div className="absolute left-[233px] overflow-clip size-[24px] top-[789.5px]" data-node-id="422:2912" data-name="Icon / check">
        <div className="absolute h-[24px] left-[0.92px] top-0 w-[22.154px]" data-node-id="422:2913" data-name="Checklist / clipboard">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgChecklistClipboard} />
        </div>
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[245px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:2917" style={{ fontVariationSettings: '"wdth" 100' }}>
        Luyện đề
      </p>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[343px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:2918" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nhóm
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[44px] left-[24px] rounded-[12px] top-[132px] w-[345px]" data-node-id="422:2919" data-name="Search" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[40px] text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[147px] w-[300px]" data-node-id="422:2920" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tìm tên thư mục hoặc bộ thẻ...
      </p>
      <div className="absolute bg-[#edebff] h-[26px] left-[24px] rounded-[13px] top-[192px] w-[70px]" data-node-id="422:2921" data-name="Pill Tất cả" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[59px] text-[#6158ef] text-[11px] text-center top-[197px] w-[64px]" data-node-id="422:2922" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tất cả
      </p>
      <div className="absolute bg-white h-[26px] left-[105px] rounded-[13px] top-[192px] w-[78px]" data-node-id="422:2923" data-name="Pill Của tôi" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[144px] text-[11px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[197px] w-[72px]" data-node-id="422:2924" style={{ fontVariationSettings: '"wdth" 100' }}>
        Của tôi
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[16px] top-[253px] w-[342px]" data-node-id="422:2925" style={{ fontVariationSettings: '"wdth" 100' }}>
        Bộ flashcard
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[76px] left-[24px] overflow-clip rounded-[16px] top-[289px] w-[345px]" data-node-id="422:2926" data-name="Card / Tiếng Anh B1">
        <div className="absolute bg-[#6158ef] h-[44px] left-[12px] rounded-[2px] top-[15px] w-[4px]" data-node-id="422:2927" data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[27px] text-[#19243e] text-[15px] top-[13px] w-[295px]" data-node-id="422:2928" style={{ fontVariationSettings: '"wdth" 100' }}>
          Tiếng Anh B1
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[27px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[41px] w-[295px]" data-node-id="422:2929" style={{ fontVariationSettings: '"wdth" 100' }}>
          120 thẻ · Đã học 72%
        </p>
      </div>
      <div className="absolute left-[339px] size-[20px] top-[316.5px]" data-node-id="422:2930" data-name="Icon / chevron-right">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronRight} />
      </div>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[76px] left-[24px] overflow-clip rounded-[16px] top-[377px] w-[345px]" data-node-id="422:2932" data-name="Card / Kiến trúc mạng">
        <div className="absolute bg-[#6158ef] h-[44px] left-[12px] rounded-[2px] top-[15px] w-[4px]" data-node-id="422:2933" data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[27px] text-[#19243e] text-[15px] top-[13px] w-[295px]" data-node-id="422:2934" style={{ fontVariationSettings: '"wdth" 100' }}>
          Kiến trúc mạng
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[27px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[41px] w-[295px]" data-node-id="422:2935" style={{ fontVariationSettings: '"wdth" 100' }}>
          86 thẻ · Có 24 hình ảnh
        </p>
      </div>
      <div className="absolute left-[339px] size-[20px] top-[404.5px]" data-node-id="422:2936" data-name="Icon / chevron-right">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronRight} />
      </div>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[76px] left-[24px] overflow-clip rounded-[16px] top-[465px] w-[345px]" data-node-id="422:2938" data-name="Card / Thuật ngữ CNTT">
        <div className="absolute bg-[#6158ef] h-[44px] left-[12px] rounded-[2px] top-[15px] w-[4px]" data-node-id="422:2939" data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[27px] text-[#19243e] text-[15px] top-[13px] w-[295px]" data-node-id="422:2940" style={{ fontVariationSettings: '"wdth" 100' }}>
          Thuật ngữ CNTT
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[27px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[41px] w-[295px]" data-node-id="422:2941" style={{ fontVariationSettings: '"wdth" 100' }}>
          56 thẻ · Đã học 21%
        </p>
      </div>
      <div className="absolute left-[339px] size-[20px] top-[492.5px]" data-node-id="422:2942" data-name="Icon / chevron-right">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronRight} />
      </div>
      <div className="absolute bg-[#6158ef] h-[48px] left-[24px] rounded-[14px] top-[681px] w-[345px]" data-node-id="422:2944" data-name="CTA / ＋  Tạo bộ flashcard" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[196.5px] text-[14px] text-center text-white top-[695.5px] w-[329px]" data-node-id="422:2945" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tạo bộ flashcard
      </p>
      <div className="absolute bg-[rgba(255,255,255,0)] h-[77px] left-[24px] top-[289px] w-[345px]" data-node-id="422:2946" data-name="PROTOTYPE / Mở thẻ có hình ảnh" />
      <div className="absolute bg-[rgba(255,255,255,0)] h-[48px] left-[24px] top-[681px] w-[345px]" data-node-id="422:2947" data-name="PROTOTYPE / Tạo flashcard" />
      <div className="absolute bg-[rgba(255,255,255,0)] h-[69px] left-[200px] top-[781px] w-[89px]" data-node-id="422:2948" data-name="PROTOTYPE / Bottom nav 2" />
      <div className="absolute bg-[rgba(255,255,255,0)] h-[69px] left-[298px] top-[781px] w-[89px]" data-node-id="422:2949" data-name="PROTOTYPE / Bottom nav 3" />
      <div className="absolute bg-[rgba(255,255,255,0)] h-[48px] left-[325px] top-[47.5px] w-[52px]" data-node-id="422:2950" data-name="PROTOTYPE / Avatar / hồ sơ" />
      <div className="absolute left-[331px] size-[24px] top-[789.5px]" data-node-id="422:2951" data-name="Icon / group (Lucide users)">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconGroupLucideUsers} />
      </div>
      <div className="absolute bg-[rgba(255,255,255,0)] h-[69px] left-[4px] top-[781px] w-[89px]" data-node-id="422:2953" data-name="PROTOTYPE / Bottom nav 0 • route" />
      <a className="absolute bg-[rgba(255,255,255,0)] block border-[0.5px] border-[rgba(0,0,0,0.35)] border-solid cursor-pointer h-[28px] left-[289px] overflow-clip rounded-[6px] top-[249px] w-[80px]" data-node-id="422:2954" data-name="Button / Sắp xếp">
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[10.5px] text-[#1a1a1a] text-[16px] text-left top-[3.5px] whitespace-nowrap" data-node-id="422:2955" style={{ fontVariationSettings: '"wdth" 100' }}>
          Sắp xếp
        </p>
      </a>
      <div className="absolute bg-white border border-[#d9d9d9] border-solid h-[160px] left-[189px] overflow-clip rounded-[8px] shadow-[0px_4px_12px_0px_rgba(0,0,0,0.12)] top-[285px] w-[180px]" data-node-id="422:2956" data-name="Dropdown / Sắp xếp">
        <ComponentFlashcardCpTenAZZA className="absolute bg-[rgba(255,255,255,0)] cursor-pointer h-[72px] left-[-1px] top-[7px] w-[180px]" />
        <ComponentFlashcardCpThiGianMiCu className="absolute bg-[rgba(255,255,255,0)] cursor-pointer h-[72px] left-[-1px] top-[79px] w-[180px]" selected="None" />
      </div>
    </div>
  );
}
SUPER CRITICAL: The generated React+Tailwind code MUST be converted to match the target project's technology stack and styling system.
1. Analyze the target codebase to identify: technology stack, styling approach, component patterns, and design tokens
2. Convert React syntax to the target framework/library
3. Transform all Tailwind classes to the target styling system while preserving exact visual design
4. Follow the project's existing patterns and conventions
DO NOT install any Tailwind as a dependency unless the user instructs you to do so.

Node ids have been added to the code as data attributes, e.g. `data-node-id="1:2"`.
The generated code contains image and SVG URL constants, e.g. const image = `${assetPathPrefix}/<asset file name>`, where assetPathPrefix is declared once at the top of the code and every asset URL interpolates it. These URLs are temporary download sources and expire after 7 days. Download each asset into the project with curl -L, then replace its URL in the generated code with a reference to the downloaded asset. Never use the temporary URLs as runtime image sources.

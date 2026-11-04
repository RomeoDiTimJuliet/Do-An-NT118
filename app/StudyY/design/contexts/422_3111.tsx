const assetPathPrefix = "https://www.figma.com/api/mcp/asset/540f608e-1009-47ac-9837-85a28db11077";
const imgBox = `${assetPathPrefix}/21b07.svg`;
const imgIconHome = `${assetPathPrefix}/face2.svg`;
const imgStar1 = `${assetPathPrefix}/c1a89.svg`;
const imgLine1 = `${assetPathPrefix}/c7f45.svg`;
const imgChecklistClipboard = `${assetPathPrefix}/19f28.svg`;
const imgIconChevronRight = `${assetPathPrefix}/f5153.svg`;
const imgIconGroupLucideUsers = `${assetPathPrefix}/eab5b.svg`;

type ComponentCpSLngNhiuItProps = {
  className?: string;
  selected?: "First" | "Second" | "None";
};

function ComponentCpSLngNhiuIt({ className, selected = "First" }: ComponentCpSLngNhiuItProps) {
  const isNone = selected === "None";
  const isSecond = selected === "Second";
  return (
    <div className={className || "bg-[rgba(255,255,255,0)] h-[72px] relative w-[180px]"} id={isNone ? "node-422_1334" : isSecond ? "node-422_1326" : "node-422_1318"}>
      <button className="absolute bg-[rgba(255,255,255,0)] block h-[36px] left-0 overflow-clip top-0 w-[180px]" id={isNone ? "node-422_1335" : isSecond ? "node-422_1327" : "node-422_1319"} data-name="Row 1">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[14px] text-[#262626] text-[14px] text-left top-[10px] whitespace-nowrap" id={isNone ? "node-422_1336" : isSecond ? "node-422_1328" : "node-422_1320"} style={{ fontVariationSettings: '"wdth" 100' }}>{`nhiều nhất->ít nhất`}</p>
        <div className={`absolute left-[150px] size-[16px] top-[10px] ${["Second", "None"].includes(selected) ? "bg-white border border-[#ccd1d9] border-solid rounded-[4px]" : ""}`} id={isNone ? "node-422_1337" : isSecond ? "node-422_1329" : "node-422_1321"} data-name="Box">
          {selected === "First" && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBox} />}
        </div>
      </button>
      <button className="absolute bg-[rgba(255,255,255,0)] block h-[36px] left-0 overflow-clip top-[36px] w-[180px]" id={isNone ? "node-422_1338" : isSecond ? "node-422_1330" : "node-422_1323"} data-name="Row 2">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[14px] text-[#262626] text-[14px] text-left top-[10px] whitespace-nowrap" id={isNone ? "node-422_1339" : isSecond ? "node-422_1331" : "node-422_1324"} style={{ fontVariationSettings: '"wdth" 100' }}>{`ít nhất->nhiều nhất`}</p>
        <div className={`absolute left-[150px] size-[16px] top-[10px] ${isSecond ? "" : "bg-white border border-[#ccd1d9] border-solid rounded-[4px]"}`} id={isNone ? "node-422_1340" : isSecond ? "node-422_1332" : "node-422_1325"} data-name="Box">
          {isSecond && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBox} />}
        </div>
      </button>
    </div>
  );
}

type ComponentCpThiGianMiCuProps = {
  className?: string;
  selected?: "First" | "Second" | "None";
};

function ComponentCpThiGianMiCu({ className, selected = "First" }: ComponentCpThiGianMiCuProps) {
  const isNone = selected === "None";
  const isSecond = selected === "Second";
  return (
    <div className={className || "bg-[rgba(255,255,255,0)] h-[72px] relative w-[180px]"} id={isNone ? "node-422_3346" : isSecond ? "node-422_3338" : "node-422_3330"}>
      <button className="absolute bg-[rgba(255,255,255,0)] block h-[36px] left-0 overflow-clip top-0 w-[180px]" id={isNone ? "node-422_3347" : isSecond ? "node-422_3339" : "node-422_3331"} data-name="Row 1">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[14px] text-[#262626] text-[14px] text-left top-[10px] whitespace-nowrap" id={isNone ? "node-422_3348" : isSecond ? "node-422_3340" : "node-422_3332"} style={{ fontVariationSettings: '"wdth" 100' }}>{`mới nhất->cũ nhất`}</p>
        <div className={`absolute left-[150px] size-[16px] top-[10px] ${["Second", "None"].includes(selected) ? "bg-white border border-[#ccd1d9] border-solid rounded-[4px]" : ""}`} id={isNone ? "node-422_3349" : isSecond ? "node-422_3341" : "node-422_3333"} data-name="Box">
          {selected === "First" && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBox} />}
        </div>
      </button>
      <button className="absolute bg-[rgba(255,255,255,0)] block h-[36px] left-0 overflow-clip top-[36px] w-[180px]" id={isNone ? "node-422_3350" : isSecond ? "node-422_3342" : "node-422_3335"} data-name="Row 2">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[14px] text-[#262626] text-[14px] text-left top-[10px] whitespace-nowrap" id={isNone ? "node-422_3351" : isSecond ? "node-422_3343" : "node-422_3336"} style={{ fontVariationSettings: '"wdth" 100' }}>{`cũ nhất->mới nhất`}</p>
        <div className={`absolute left-[150px] size-[16px] top-[10px] ${isSecond ? "" : "bg-white border border-[#ccd1d9] border-solid rounded-[4px]"}`} id={isNone ? "node-422_3352" : isSecond ? "node-422_3344" : "node-422_3337"} data-name="Box">
          {isSecond && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBox} />}
        </div>
      </button>
    </div>
  );
}

type ComponentCpTenAZZAProps = {
  className?: string;
  selected?: "First" | "Second" | "None";
};

function ComponentCpTenAZZA({ className, selected = "First" }: ComponentCpTenAZZAProps) {
  const isNone = selected === "None";
  const isSecond = selected === "Second";
  return (
    <div className={className || "bg-[rgba(255,255,255,0)] h-[72px] relative w-[180px]"} id={isNone ? "node-422_3322" : isSecond ? "node-422_3314" : "node-422_3306"}>
      <button className="absolute bg-[rgba(255,255,255,0)] block h-[36px] left-0 overflow-clip top-0 w-[180px]" id={isNone ? "node-422_3323" : isSecond ? "node-422_3315" : "node-422_3307"} data-name="Row 1">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[14px] text-[#262626] text-[14px] text-left top-[10px] whitespace-nowrap" id={isNone ? "node-422_3324" : isSecond ? "node-422_3316" : "node-422_3308"} style={{ fontVariationSettings: '"wdth" 100' }}>{`A->Z`}</p>
        <div className={`absolute left-[150px] size-[16px] top-[10px] ${["Second", "None"].includes(selected) ? "bg-white border border-[#ccd1d9] border-solid rounded-[4px]" : ""}`} id={isNone ? "node-422_3325" : isSecond ? "node-422_3317" : "node-422_3309"} data-name="Box">
          {selected === "First" && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBox} />}
        </div>
      </button>
      <button className="absolute bg-[rgba(255,255,255,0)] block h-[36px] left-0 overflow-clip top-[36px] w-[180px]" id={isNone ? "node-422_3326" : isSecond ? "node-422_3318" : "node-422_3311"} data-name="Row 2">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[14px] text-[#262626] text-[14px] text-left top-[10px] whitespace-nowrap" id={isNone ? "node-422_3327" : isSecond ? "node-422_3319" : "node-422_3312"} style={{ fontVariationSettings: '"wdth" 100' }}>{`Z->A`}</p>
        <div className={`absolute left-[150px] size-[16px] top-[10px] ${isSecond ? "" : "bg-white border border-[#ccd1d9] border-solid rounded-[4px]"}`} id={isNone ? "node-422_3328" : isSecond ? "node-422_3320" : "node-422_3313"} data-name="Box">
          {isSecond && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBox} />}
        </div>
      </button>
    </div>
  );
}

export default function Screen502SpXp() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:3111" data-name="SCREEN 5 | 02 • Sắp xếp">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:3112" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <div className="absolute bg-[#edebff] left-[330px] rounded-[20px] size-[40px] top-[49px]" data-node-id="422:3113" data-name="Avatar / open profile" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[350px] text-[#6158ef] text-[14px] text-center top-[60px] w-[38px]" data-node-id="422:3114" style={{ fontVariationSettings: '"wdth" 100' }}>
        ĐN
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[22px] top-[54px] w-[292px]" data-node-id="422:3115" style={{ fontVariationSettings: '"wdth" 100' }}>
        Danh sách phòng học
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[342px]" data-node-id="422:3116" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nhóm chat và phòng học
      </p>
      <div className="absolute bg-white h-[74px] left-0 top-[778px] w-[393px]" data-node-id="422:3117" data-name="BOTTOM NAV • 4 mục" />
      <div className="absolute bg-[#e5eaf3] h-px left-0 top-[778px] w-[393px]" data-node-id="422:3118" data-name="Rectangle" />
      <div className="absolute left-[37px] size-[24px] top-[789.5px]" data-node-id="422:3119" data-name="Icon / home">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconHome} />
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[49px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:3121" style={{ fontVariationSettings: '"wdth" 100' }}>
        Trang chủ
      </p>
      <div className="absolute left-[135px] overflow-clip size-[24px] top-[789.5px]" data-node-id="422:3122" data-name="Icon / library">
        <div className="absolute contents left-[1.53px] top-0" data-node-id="422:3123" data-name="Flashcard / Custom icon">
          <div className="absolute border-[0.462px] border-black border-solid h-[20.308px] left-[1.53px] pointer-events-none rounded-[1.846px] top-[3.69px] w-[12.923px]" data-node-id="422:3124">
            <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.846px]" />
            <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.846px_0.277px_rgba(0,0,0,0.2)]" />
          </div>
          <div className="absolute border-[0.462px] border-black border-solid h-[20.308px] left-[1.53px] pointer-events-none rounded-[1.846px] top-[3.69px] w-[12.923px]" data-node-id="422:3125">
            <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.846px]" />
            <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.846px_1.846px_rgba(0,0,0,0.2)]" />
          </div>
          <div className="absolute flex h-[22.243px] items-center justify-center left-[2.64px] top-[0.88px] w-[16.253px]" data-node-id="422:3126">
            <div className="flex-none rotate-10">
              <div className="border-[0.462px] border-black border-solid h-[20.308px] pointer-events-none relative rounded-[1.846px] w-[12.923px]">
                <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.846px]" />
                <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.846px_0.277px_rgba(0,0,0,0.2)]" />
              </div>
            </div>
          </div>
          <div className="absolute flex h-[23.503px] items-center justify-center left-[3.38px] top-0 w-[19.089px]" data-node-id="422:3127">
            <div className="flex-none rotate-20">
              <div className="bg-[#d9d9d9] border-[0.462px] border-black border-solid h-[20.308px] relative rounded-[1.846px] w-[12.923px]" />
            </div>
          </div>
          <div className="absolute flex items-center justify-center left-[8.92px] size-[9.465px] top-[4.62px]" data-node-id="422:3128">
            <div className="flex-none rotate-20">
              <div className="relative size-[7.385px]">
                <div className="absolute inset-[0_2.45%_9.55%_2.45%]">
                  <img alt="" className="block max-w-none size-full" src={imgStar1} />
                </div>
              </div>
            </div>
          </div>
          <div className="absolute flex h-[4.473px] items-center justify-center left-[6.15px] top-[12px] w-[11.631px]" data-node-id="422:3129">
            <div className="flex-none rotate-[21.04deg]">
              <div className="h-0 relative w-[12.462px]">
                <div className="absolute inset-[-0.18px_0_0_0]">
                  <img alt="" className="block max-w-none size-full" src={imgLine1} />
                </div>
              </div>
            </div>
          </div>
          <div className="absolute flex h-[6.964px] items-center justify-center left-[4.98px] top-[13.88px] w-[9.836px]" data-node-id="422:3130">
            <div className="flex-none rotate-[21.04deg]">
              <p className="[word-break:break-word] font-['Inter:Regular'] font-normal leading-[normal] not-italic relative text-[#141414] text-[3.231px] whitespace-nowrap">Abc...</p>
            </div>
          </div>
        </div>
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[147px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:3131" style={{ fontVariationSettings: '"wdth" 100' }}>
        Flashcard
      </p>
      <div className="absolute left-[233px] overflow-clip size-[24px] top-[789.5px]" data-node-id="422:3132" data-name="Icon / check">
        <div className="absolute h-[24px] left-[0.92px] top-0 w-[22.154px]" data-node-id="422:3133" data-name="Checklist / clipboard">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgChecklistClipboard} />
        </div>
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[245px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:3137" style={{ fontVariationSettings: '"wdth" 100' }}>
        Luyện đề
      </p>
      <div className="absolute bg-[#edebff] h-[30px] left-[311px] rounded-[14px] top-[786.5px] w-[64px]" data-node-id="422:3138" data-name="Selected" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[343px] text-[#6158ef] text-[10px] text-center top-[824px] w-[86px]" data-node-id="422:3139" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nhóm
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[47px] left-[24px] rounded-[13px] top-[135px] w-[345px]" data-node-id="422:3140" data-name="Search groups" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[43px] text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[151px] w-[297px]" data-node-id="422:3141" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tìm phòng học, nhóm...
      </p>
      <div className="absolute bg-[#edebff] h-[26px] left-[24px] rounded-[13px] top-[196px] w-[123px]" data-node-id="422:3142" data-name="Pill Phòng của tôi" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[85.5px] text-[#6158ef] text-[11px] text-center top-[201px] w-[117px]" data-node-id="422:3143" style={{ fontVariationSettings: '"wdth" 100' }}>
        Phòng của tôi
      </p>
      <div className="absolute bg-white h-[26px] left-[160px] rounded-[13px] top-[196px] w-[94px]" data-node-id="422:3144" data-name="Pill Khám phá" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[207px] text-[11px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[201px] w-[88px]" data-node-id="422:3145" style={{ fontVariationSettings: '"wdth" 100' }}>
        Khám phá
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[16px] top-[263px] w-[342px]" data-node-id="422:3146" style={{ fontVariationSettings: '"wdth" 100' }}>
        Phòng học đang hoạt động
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[76px] left-[24px] overflow-clip rounded-[16px] top-[306px] w-[345px]" data-node-id="422:3147" data-name="Card / NT118 - Đồ án nhóm 15">
        <div className="absolute bg-[#6158ef] h-[44px] left-[12px] rounded-[2px] top-[15px] w-[4px]" data-node-id="422:3148" data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[27px] text-[#19243e] text-[15px] top-[13px] w-[295px]" data-node-id="422:3149" style={{ fontVariationSettings: '"wdth" 100' }}>
          NT118 - Đồ án nhóm 15
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[27px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[41px] w-[295px]" data-node-id="422:3150" style={{ fontVariationSettings: '"wdth" 100' }}>{`5/8 thành viên · Micro & camera`}</p>
      </div>
      <div className="absolute left-[339px] size-[20px] top-[333.5px]" data-node-id="422:3151" data-name="Icon / chevron-right">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronRight} />
      </div>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[76px] left-[24px] overflow-clip rounded-[16px] top-[394px] w-[345px]" data-node-id="422:3153" data-name="Card / English Speaking Room">
        <div className="absolute bg-[#6158ef] h-[44px] left-[12px] rounded-[2px] top-[15px] w-[4px]" data-node-id="422:3154" data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[27px] text-[#19243e] text-[15px] top-[13px] w-[295px]" data-node-id="422:3155" style={{ fontVariationSettings: '"wdth" 100' }}>
          English Speaking Room
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[27px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[41px] w-[295px]" data-node-id="422:3156" style={{ fontVariationSettings: '"wdth" 100' }}>
          8/12 thành viên · Mic được bật
        </p>
      </div>
      <div className="absolute left-[339px] size-[20px] top-[421.5px]" data-node-id="422:3157" data-name="Icon / chevron-right">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronRight} />
      </div>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[76px] left-[24px] overflow-clip rounded-[16px] top-[482px] w-[345px]" data-node-id="422:3159" data-name="Card / Cùng học buổi tối">
        <div className="absolute bg-[#6158ef] h-[44px] left-[12px] rounded-[2px] top-[15px] w-[4px]" data-node-id="422:3160" data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[27px] text-[#19243e] text-[15px] top-[13px] w-[295px]" data-node-id="422:3161" style={{ fontVariationSettings: '"wdth" 100' }}>
          Cùng học buổi tối
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[27px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[41px] w-[295px]" data-node-id="422:3162" style={{ fontVariationSettings: '"wdth" 100' }}>
          3/10 thành viên · Phòng không camera
        </p>
      </div>
      <div className="absolute left-[339px] size-[20px] top-[509.5px]" data-node-id="422:3163" data-name="Icon / chevron-right">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronRight} />
      </div>
      <div className="absolute bg-[#6158ef] h-[48px] left-[24px] rounded-[14px] top-[690px] w-[345px]" data-node-id="422:3165" data-name="CTA / ＋  Tạo phòng học mới" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[196.5px] text-[14px] text-center text-white top-[704.5px] w-[329px]" data-node-id="422:3166" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tạo phòng học mới
      </p>
      <div className="absolute bg-[rgba(255,255,255,0)] h-[77px] left-[24px] top-[306px] w-[345px]" data-node-id="422:3167" data-name="PROTOTYPE / Vào danh sách phòng" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[24px] top-[690px] w-[345px]" data-node-id="422:3168" data-name="PROTOTYPE / Tạo phòng" />
      <div className="absolute bg-[rgba(255,255,255,0)] h-[69px] left-[4px] top-[781px] w-[89px]" data-node-id="422:3169" data-name="PROTOTYPE / Bottom nav 0" />
      <div className="absolute bg-[rgba(255,255,255,0)] h-[69px] left-[102px] top-[781px] w-[89px]" data-node-id="422:3170" data-name="PROTOTYPE / Bottom nav 1" />
      <div className="absolute bg-[rgba(255,255,255,0)] h-[48px] left-[325px] top-[47.5px] w-[52px]" data-node-id="422:3171" data-name="PROTOTYPE / Avatar / hồ sơ" />
      <div className="absolute left-[331px] size-[24px] top-[789.5px]" data-node-id="422:3172" data-name="Icon / group (Lucide users)">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconGroupLucideUsers} />
      </div>
      <div className="absolute bg-[rgba(255,255,255,0)] h-[69px] left-[200px] top-[781px] w-[89px]" data-node-id="422:3174" data-name="PROTOTYPE / Bottom nav 2 • route" />
      <a className="absolute bg-[rgba(255,255,255,0)] block border-[0.5px] border-[rgba(0,0,0,0.35)] border-solid cursor-pointer h-[28px] left-[297px] overflow-clip rounded-[6px] top-[259px] w-[80px]" data-node-id="422:3175" data-name="Button / Sắp xếp">
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[10.5px] text-[#1a1a1a] text-[16px] text-left top-[3.5px] whitespace-nowrap" data-node-id="422:3176" style={{ fontVariationSettings: '"wdth" 100' }}>
          Sắp xếp
        </p>
      </a>
      <div className="absolute bg-white border border-[#d9d9d9] border-solid h-[232px] left-[197px] overflow-clip rounded-[8px] shadow-[0px_4px_12px_0px_rgba(0,0,0,0.12)] top-[295px] w-[180px]" data-node-id="422:3177" data-name="Dropdown / Sắp xếp">
        <ComponentCpTenAZZA className="absolute bg-[rgba(255,255,255,0)] cursor-pointer h-[72px] left-[-1px] top-[7px] w-[180px]" />
        <ComponentCpThiGianMiCu className="absolute bg-[rgba(255,255,255,0)] cursor-pointer h-[72px] left-[-1px] top-[79px] w-[180px]" selected="None" />
        <ComponentCpSLngNhiuIt className="absolute bg-[rgba(255,255,255,0)] cursor-pointer h-[72px] left-[-1px] top-[151px] w-[180px]" selected="None" />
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
